package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.MovieBatch
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.serverCatalog
import com.niks0n.movieforevening.testing.testCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MoviePoolTest {
    @Test fun demoShowsEachMovieOnlyOnce() = runBlocking {
        val pool = MoviePool(testCatalog, Selection())
        val batches = List(4) { pool.nextBatch()!! }
        assertEquals(listOf(5, 5, 5, 5), batches.map { it.movies.size })
        assertEquals(listOf(true, true, true, false), batches.map { it.hasMore })
        assertEquals(testCatalog.movies.filter { it.kind == ContentType.MOVIE }.toSet(),
            batches.flatMap { it.movies }.toSet())
        assertNull(pool.nextBatch())
    }

    @Test fun smallFilteredDeckCanBeExhaustedImmediately() = runBlocking {
        val selection = Selection(setOf("Детектив", "Фантастика"), 100)
        val pool = MoviePool(testCatalog, selection)
        val batch = pool.nextBatch()!!
        assertEquals(setOf("Гравитация", "Верёвка"), batch.movies.map { it.title }.toSet())
        assertFalse(batch.hasMore)
        assertNull(pool.nextBatch())
    }

    @Test fun cursorIsEncodedWithoutChangingFilters() {
        val selection = Selection(setOf("Комедия", "Драма"), 120)
        val first = serverCatalog.request(selection, null)
        assertFalse(first.has("cursor"))
        first.addProperty("cursor", "a+b/=")
        assertEquals(first, serverCatalog.request(selection, "a+b/="))
        val last = """{"movies":[],"hasMore":false,"nextCursor":"tail"}"""
        assertNull(CloudflareResponse.parse(last.reader()).next)
    }

    @Test fun duplicatesFilteredPagesRetryAndCursorCycles() = runBlocking {
        val filters = Selection(setOf("Драма"))
        val calls = mutableListOf<String?>()
        val (drama, comedy, _, otherDrama) = testCatalog.movies
        val pool = MoviePool({ selection, cursor ->
            assertEquals(filters, selection)
            calls += cursor
            when (cursor) {
                null -> CatalogPage(listOf(drama, drama), "second")
                "second" -> CatalogPage(listOf(drama, comedy), "third")
                "third" -> {
                    if (calls.size == 3) throw java.io.IOException()
                    CatalogPage(listOf(otherDrama), "second")
                }
                else -> error("Unexpected cursor")
            }
        }, filters)
        assertEquals(MovieBatch(listOf(drama), true), pool.nextBatch())
        try {
            pool.nextBatch()
            fail("Expected a transient catalog error")
        } catch (_: CatalogError) { }
        assertEquals(MovieBatch(listOf(otherDrama), false), pool.nextBatch())
        assertNull(pool.nextBatch())
        assertEquals(listOf(null, "second", "third", "third"), calls)
    }

    @Test fun duplicateOnlyTailIsExhausted() = runBlocking {
        val pool = MoviePool( { _, cursor ->
            CatalogPage(testCatalog.movies, if (cursor == null) "last" else null)
        }, Selection())
        assertTrue(pool.nextBatch()!!.hasMore)
        assertNull(pool.nextBatch())
        assertNull(pool.nextBatch())
    }
}
