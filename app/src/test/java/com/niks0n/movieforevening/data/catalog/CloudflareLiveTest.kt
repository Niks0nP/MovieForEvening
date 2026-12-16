package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.ProductionRegion
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.SeriesStatus
import com.niks0n.movieforevening.testing.defaults
import com.niks0n.movieforevening.testing.serverCatalog
import com.niks0n.movieforevening.testing.stringLookup
import kotlinx.coroutines.runBlocking
import com.google.gson.JsonParser
import java.net.URL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Optional contract checks against the public Worker and its real catalog. */
class CloudflareLiveTest {
    @Before fun enabled() {
        assumeTrue(System.getenv("GLYANEM_LIVE_TEST") == "1")
    }

    @Test fun twoServerPagesContainDifferentRealCards() = runBlocking {
        val pool = MoviePool(serverCatalog, Selection())
        assertFalse(pool.demo)
        val seen = mutableSetOf<String>()
        repeat(2) {
            val batch = pool.nextBatch()!!
            assertEquals(ONLINE_BATCH_SIZE, batch.movies.size)
            for (movie in batch.movies) {
                assertTrue(movie.id.startsWith("tmdb:") && !movie.testData && movie.isValid())
                assertTrue(seen.add(movie.id))
                assertTrue(movie.poster?.startsWith("https://image.tmdb.org/") == true)
                assertTrue(movie.description.isNotBlank())
                assertNotNull(movie.imdbRating)
            }
        }
        assertEquals(80, seen.size)
    }

    @Test fun unrestrictedPoolShowsAllSourceIdsOnce() = runBlocking {
        val selection = Selection(maxMinutes = Selection.ANY_DURATION, filters = MovieFilters(contentType = null))
        val pool = MoviePool(serverCatalog, selection)
        val expected = System.getenv("GLYANEM_EXPECTED_MOVIES")?.toInt()
            ?: URL("${CloudflareCatalog.BASE_URL}/stats").openConnection().apply {
                connectTimeout = 8_000
                readTimeout = 14_000
            }.getInputStream().bufferedReader().use {
                JsonParser.parseReader(it).asJsonObject.getAsJsonObject("stats").get("catalogTotal").asInt
            }
        val ids = mutableSetOf<String>()
        while (true) {
            val page = pool.nextBatch() ?: break
            for (movie in page.movies) assertTrue(ids.add(movie.id))
            assertTrue(ids.size <= expected)
            assertEquals(ids.size < expected, page.hasMore)
        }
        assertTrue(ids.isNotEmpty())
        assertEquals(expected, ids.size)
    }

    @Test fun liveSeriesHaveMetadataAndRespectFilters() = runBlocking {
        for (type in ContentType.entries.filter { it.episodic }) {
            val selection = Selection(filters = MovieFilters(contentType = type))
            val shows = serverCatalog.load(selection, null).movies
            assertTrue(shows.isNotEmpty())
            assertTrue(shows.all { it.id.startsWith("tmdb:tv:") && it.series != null && selection.allows(it) })
        }
        val filters = MovieFilters(contentType = null, completedOnly = true, miniSeriesOnly = true)
        val limited = serverCatalog.load(Selection(filters = filters), null).movies
        assertTrue(limited.isNotEmpty() && limited.all { filters.allows(it) && it.series?.status == SeriesStatus.ENDED })
    }

    @Test fun defaultAndCombinedFiltersWork() = runBlocking {
        assertEquals(40, MoviePool(serverCatalog, Selection()).nextBatch()?.movies?.size)
        val choice = Selection(
            setOf("Комедия", "Приключения"), 120,
            MovieFilters(contentType = null, minImdb = 7.0, yearFrom = 2010, regions = setOf(ProductionRegion.EUROPE)),
        )
        val page = serverCatalog.load(choice, null)
        assertTrue(page.movies.isNotEmpty())
        assertTrue(page.movies.all(choice::allows))
    }

    @Test fun allMoodsReturnEnglishCardsWithoutManualFilters() = runBlocking {
        for (mood in Mood.entries) {
            val api = CloudflareCatalog(stringLookup(defaults), "en", mood)
            val batch = MoviePool(api, Selection()).nextBatch()
            assertNotNull(mood.name, batch)
            assertTrue(mood.name, batch!!.movies.all { it.title == it.englishTitle })
        }
    }
}
