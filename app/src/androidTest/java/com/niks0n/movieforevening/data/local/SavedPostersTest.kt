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
import com.niks0n.movieforevening.model.Movie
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
