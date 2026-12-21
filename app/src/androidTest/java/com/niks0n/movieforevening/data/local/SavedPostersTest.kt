package com.niks0n.movieforevening.data.local

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.network.NetworkFetcher
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.niks0n.movieforevening.data.MovieRepository
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.data.network.PosterApi
import com.niks0n.movieforevening.data.network.RetrofitPosterClient
import com.niks0n.movieforevening.data.network.thumbnailUrl
import com.niks0n.movieforevening.model.Credit
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.TitleDetails
import com.niks0n.movieforevening.model.TitleInfo
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Response
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoilApi::class)
class SavedPostersTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule val temp = TemporaryFolder(context.cacheDir)
    private val folder get() = File(temp.root, "saved")
    private val url = "https://image.tmdb.org/t/p/w500/test.jpg"
    private val movie = Movie("movie:1", "Film", 2024, 105, listOf("Drama"), "Description", poster = url)
    private val requests = AtomicInteger()
    private var beforeResponse: suspend () -> Unit = {}
    private val api = object : PosterApi {
        override suspend fun poster(url: String, headers: Headers): Response<ResponseBody> {
            requests.incrementAndGet()
            beforeResponse()
            val output = ByteArrayOutputStream()
            Bitmap.createBitmap(500, 750, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.JPEG, 90, output)
            return Response.success(output.toByteArray().toResponseBody("image/jpeg".toMediaType()))
        }
    }
    private val loader by lazy {
        ImageLoader.Builder(context)
            .diskCache(DiskCache.Builder().directory(temp.newFolder("coil").toOkioPath()).build())
            .components { add(NetworkFetcher.Factory(networkClient = { RetrofitPosterClient(api) })) }
            .build()
    }

    private fun posters() = SavedPosters(context, folder) { loader }

    @Test fun detailsAndPhotosSurviveRestartOfflineAndLeaveWithBookmark() = runBlocking {
        val root = temp.newFolder("details")
        val saved = movie.copy(id = "tmdb:123", imdbRating = 8.0)
        val photo = "https://image.tmdb.org/t/p/w185/person.jpg"
        val backdrop = "https://image.tmdb.org/t/p/w780/view.jpg"
        val info = TitleInfo(
            backdrop = backdrop,
            imdbVotes = 1234,
            directors = listOf(Credit("Director", photo = photo)),
            cast = listOf(Credit("Actor", character = "Alex", photo = photo)),
        )
        val expected = TitleDetails(saved, listOf("US"), info)
        val first = SavedDetails(context, posters(), root) { _, _ -> expected }
        first.sync(listOf(saved), saved).join()
        assertEquals(2, requests.get())
        loader.memoryCache?.clear()
        loader.diskCache?.clear()
        beforeResponse = { throw IOException("offline") }
        val restored = SavedDetails(context, posters(), root) { _, _ -> throw IOException("offline") }
        restored.sync(listOf(saved)).join()
        assertEquals(expected, restored.load(saved.id, "ru"))
        assertEquals(expected, restored.load(saved.id, "en"))
        val image = restored.image(saved.id, photo) as File
        assertTrue(image.isFile)
        assertTrue((restored.image(saved.id, backdrop) as File).isFile)
        assertEquals(2, requests.get())
        restored.sync(emptyList()).join()
        assertFalse(image.exists())
        assertTrue(root.listFiles().isNullOrEmpty())
        assertEquals(null, restored.load(saved.id, "ru"))
    }

    @Test fun openingOldBookmarkCachesEvenOffscreenCastButNotPreviewedMovies() = runBlocking {
        val root = temp.newFolder("old")
        val saved = movie.copy(id = "tmdb:123")
        val cast = (1..10).map {
            Credit("Actor $it", photo = "https://image.tmdb.org/t/p/w185/actor$it.jpg")
        }
        val store = SavedDetails(context, posters(), root) { id, _ ->
            TitleDetails(saved.copy(id = id), emptyList(), TitleInfo(cast = cast))
        }
        store.sync(listOf(saved)).join()
        assertTrue(root.listFiles().isNullOrEmpty())
        assertEquals(10, store.load(saved.id, "ru")?.info?.cast?.size)
        withTimeout(15_000.milliseconds) {
            while (root.walk().count { it.extension == "jpg" } < 10) delay(10.milliseconds)
        }
        assertEquals("tmdb:124", store.load("tmdb:124", "ru")?.movie?.id)
        assertEquals(10, requests.get())
        assertEquals(1, root.walk().count { it.extension == "json" })
    }

    @Test fun removedBookmarkCannotReappearAfterInFlightDetailsFinish() = runBlocking {
        val root = temp.newFolder("pending")
        val saved = movie.copy(id = "tmdb:654")
        val response = CompletableDeferred<TitleDetails>()
        val started = CompletableDeferred<Unit>()
        val store = SavedDetails(context, posters(), root) { _, _ ->
            started.complete(Unit)
            response.await()
        }
        withTimeout(5_000.milliseconds) {
            val pending = store.sync(listOf(saved), saved)
            started.await()
            store.sync(emptyList()).join()
            response.complete(TitleDetails(saved, emptyList(), TitleInfo()))
            pending.join()
        }
        assertTrue(root.listFiles().isNullOrEmpty())
    }

    @After fun close() {
        loader.shutdown()
    }

    @Test fun oldestBookmarkAndPosterSurviveMoreThanFiftySavesUntilRemoved() = runBlocking {
        val name = "saved-test-" + temp.root.name
        val isolated = object : ContextWrapper(context) {
            override fun getSharedPreferences(key: String, mode: Int) =
                context.getSharedPreferences(name, Context.MODE_PRIVATE)
        }
        fun repository() = MovieRepository(LocalStore(isolated), posters(), SampleCatalog(context::getString)) {
            error("Saved titles must not require the catalog")
        }
        val preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        try {
            withTimeout(15_000.milliseconds) {
                val first = repository()
                var saved = first.savePick(movie, emptyList())
                val file = first.posterFiles.first { url in it }.getValue(url)
                val newer = (2..51).map { movie.copy(id = "movie:$it", poster = null) }
                for (title in newer) saved = first.savePick(title, saved)
                val expected = newer.asReversed() + movie
                assertEquals(expected, saved)
                while ("movie:51" !in preferences.getString("history", null).orEmpty()) delay(10.milliseconds)
                assertTrue(BitmapFactory.decodeFile(file.path).width <= 342)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
                beforeResponse = { throw IOException("offline") }

                val restored = repository()
                val movies = restored.history()
                assertEquals(expected, movies)
                assertEquals(file, restored.posterFiles.first { url in it }[url])
                val request = ImageRequest.Builder(context).data(file).memoryCacheKey(file.absolutePath).build()
                assertTrue(loader.execute(request) is SuccessResult)
                assertEquals(1, requests.get())

                val resaved = restored.savePick(movie, movies)
                assertEquals(listOf(movie) + newer.asReversed(), resaved)
                assertEquals(newer.asReversed(), restored.forget(setOf(movie.id), resaved))
                restored.posterFiles.first { it.isEmpty() }
                while (url in preferences.getString("history", null).orEmpty()) delay(10.milliseconds)
                assertEquals(newer.asReversed(), LocalStore(isolated).history())
                assertFalse(file.exists())
                assertTrue(loader.memoryCache!!.keys.none { it.key == file.absolutePath })
            }
        } finally {
            context.deleteSharedPreferences(name)
        }
    }

    @Test fun oldBookmarksReuseCachedThumbnailUntilLastReferenceIsRemoved() = runBlocking {
        withTimeout(15_000.milliseconds) {
            val thumbnail = thumbnailUrl(url)
            val request = ImageRequest.Builder(context).data(thumbnail).build()
            assertTrue(loader.execute(request) is SuccessResult)
            loader.memoryCache?.clear()
            beforeResponse = { throw IOException("offline") }
            val store = posters()
            store.sync(listOf(movie, movie.copy(id = "movie:2")))
            val file = store.files.first { url in it }.getValue(url)
            store.sync(listOf(movie)).join()
            assertTrue(file.exists())
            assertEquals(1, requests.get())
            store.sync(emptyList()).join()
            assertFalse(file.exists())
            assertTrue(loader.diskCache!!.openSnapshot(thumbnail) == null)
        }
    }

    @Test fun removingDuringDownloadCancelsItAndDoesNotRecreateTheFile() = runBlocking {
        withTimeout(15_000.milliseconds) {
            val started = CompletableDeferred<Unit>()
            val cancelled = CompletableDeferred<Unit>()
            beforeResponse = {
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    cancelled.complete(Unit)
                }
            }
            val store = posters()
            store.sync(listOf(movie))
            started.await()
            store.sync(emptyList()).join()
            cancelled.await()
            assertTrue(store.files.value.isEmpty())
            assertTrue(folder.listFiles().isNullOrEmpty())
        }
    }
}
