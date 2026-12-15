package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.ProductionRegion
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.defaults
import com.niks0n.movieforevening.testing.serverCatalog
import com.niks0n.movieforevening.testing.stringLookup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Optional contract checks against the public Worker and its 144 fictional test cards. */
class CloudflareLiveTest {
    @Before fun enabled() {
        assumeTrue(System.getenv("GLYANEM_LIVE_TEST") == "1")
    }

    @Test fun serverPagesRemainOnlineEvenForTestData() = runBlocking {
        val pool = MoviePool(serverCatalog, Selection(filters = MovieFilters(contentType = null)))
        assertFalse(pool.demo)
        val seen = mutableSetOf<String>()
        val sizes = mutableListOf<Int>()
        while (true) {
            val batch = pool.nextBatch() ?: break
            sizes += batch.movies.size
            for (movie in batch.movies) {
                assertTrue(movie.testData && movie.isValid() && seen.add(movie.id))
                assertTrue(movie.title != movie.englishTitle)
            }
            assertEquals(seen.size < 144, batch.hasMore)
        }
        assertEquals(listOf(40, 40, 40, 24), sizes)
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
