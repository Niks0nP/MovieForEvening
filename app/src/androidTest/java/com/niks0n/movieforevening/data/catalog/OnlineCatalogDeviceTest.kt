package com.niks0n.movieforevening.data.catalog

import androidx.test.platform.app.InstrumentationRegistry
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.ProductionRegion
import com.niks0n.movieforevening.model.Selection
import kotlinx.coroutines.runBlocking
import com.google.gson.JsonParser
import java.net.URL
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

/** Reads the live Worker on the device. Does not vote, create rooms or modify saved picks. */
class OnlineCatalogDeviceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before fun enabled() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("glyanemLive") == "true")
    }

    @Test fun twoDecksAndReplayHaveStableIds() = runBlocking {
        val catalog = CloudflareCatalog(context::getString, "ru")
        val first = catalog.load(Selection(), null)
        assertEquals(40, first.movies.size)
        assertNotNull(first.next)
        val second = catalog.load(Selection(), first.next)
        assertEquals(40, second.movies.size)
        assertEquals(second, catalog.load(Selection(), first.next))
        val movies = first.movies + second.movies
        assertEquals(80, movies.distinctBy { it.id }.size)
        assertTrue(movies.all { !it.testData && it.id.startsWith("tmdb:") && it.imdbRating != null })
        assertTrue(movies.all { it.description.isNotBlank() && it.poster != null })
    }

    @Test fun unfilteredCatalogReachesEveryCardOnce() = runBlocking {
        val expected = InstrumentationRegistry.getArguments().getString("catalogSize")?.toInt()
            ?: URL("${CloudflareCatalog.BASE_URL}/stats").openConnection().apply {
                connectTimeout = 8_000
                readTimeout = 14_000
            }.getInputStream().bufferedReader().use {
                JsonParser.parseReader(it).asJsonObject.getAsJsonObject("stats").get("catalogTotal").asInt
            }
        val choice = Selection(maxMinutes = Selection.ANY_DURATION, filters = MovieFilters(contentType = null))
        val catalog = CloudflareCatalog(context::getString, "ru")
        val ids = mutableSetOf<String>()
        val pool = MoviePool(catalog, choice)
        val kinds = mutableSetOf<ContentType>()
        while (true) {
            val page = pool.nextBatch() ?: break
            for (movie in page.movies) {
                assertTrue(ids.add(movie.id))
                assertTrue(movie.isValid() && !movie.testData)
                kinds += movie.kind
            }
            assertTrue(ids.size <= expected)
            assertEquals(ids.size < expected, page.hasMore)
        }
        assertEquals(expected, ids.size)
        assertEquals(ContentType.entries.toSet(), kinds)
    }

    @Test fun posterDownloadsAndDecodesWithTheAppImageLoader() = runBlocking {
        val page = CloudflareCatalog(context::getString, "ru").load(Selection(), null)
        val loader = SingletonImageLoader.get(context)
        val loaded = withTimeout(30_000.milliseconds) {
            page.movies.take(3).any { movie ->
                val request = ImageRequest.Builder(context).data(movie.poster).size(320, 480).build()
                val result = loader.execute(request)
                result is SuccessResult && result.image.width > 0 && result.image.height > 0
            }
        }
        assertTrue("No poster decoded", loaded)
    }

    @Test fun genresRegionRatingsAndMissingValues() = runBlocking {
        val catalog = CloudflareCatalog(context::getString, "ru")
        val selection = Selection(
            setOf("Комедия", "Приключения"), 150,
            MovieFilters(
                minImdb = 6.5, yearFrom = 2000, maxAge = 16, minGrossUsd = 10_000_000L,
                regions = setOf(ProductionRegion.EUROPE, ProductionRegion.NORTH_AMERICA),
            ),
        )
        val page = catalog.load(selection, null)
        assertTrue(page.movies.isNotEmpty())
        assertTrue(page.movies.all(selection::allows))
        val anime = catalog.load(Selection(filters = MovieFilters(contentType = ContentType.ANIME)), null)
        assertTrue(anime.movies.isNotEmpty() && anime.movies.all { it.kind == ContentType.ANIME })
        assertFalse(anime.movies.any { it.testData })
    }

    @Test fun allSevenMoodsWorkInEnglish() = runBlocking {
        for (mood in Mood.entries) {
            val catalog = CloudflareCatalog(context::getString, "en", mood)
            val page = catalog.load(Selection(), null)
            assertTrue(mood.name, page.movies.isNotEmpty())
            assertTrue(mood.name, page.movies.all { it.title == it.englishTitle && it.kind == ContentType.MOVIE })
            if (mood == Mood.SURPRISE) {
                assertNotNull(page.next)
                val more = catalog.load(Selection(), page.next)
                assertTrue(more.movies.isNotEmpty())
                assertTrue(more.movies.none { m -> page.movies.any { it.id == m.id } })
            }
        }
    }
}
