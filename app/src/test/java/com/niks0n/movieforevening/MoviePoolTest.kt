package com.niks0n.movieforevening

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MoviePoolTest {
    @Test fun demoShowsEachMovieOnlyOnce() = runBlocking {
        val pool = MoviePool(SampleCatalog, Selection())
        val batches = List(3) { pool.nextBatch()!! }
        assertEquals(listOf(5, 5, 5), batches.map { it.movies.size })
        assertEquals(listOf(true, true, false), batches.map { it.hasMore })
        assertEquals(SampleCatalog.movies.filter { it.kind == ContentType.MOVIE }.toSet(),
            batches.flatMap { it.movies }.toSet())
        assertNull(pool.nextBatch())
    }

    @Test fun smallFilteredDeckCanBeExhaustedImmediately() = runBlocking {
        val selection = Selection(setOf("Детектив", "Фантастика"), 100)
        val pool = MoviePool(SampleCatalog, selection)
        val batch = pool.nextBatch()!!
        assertEquals(setOf("Гравитация", "Верёвка"), batch.movies.map { it.title }.toSet())
        assertFalse(batch.hasMore)
        assertNull(pool.nextBatch())
    }

    @Test fun cursorIsEncodedWithoutChangingFilters() {
        val selection = Selection(setOf("Комедия", "Драма"), 120)
        val first = PoiskKinoCatalog.urlFor(selection)
        assertFalse(first.contains("next="))
        assertEquals("$first&next=a%2Bb%2F%3D", PoiskKinoCatalog.urlFor(selection, "a+b/="))
        assertNull(PoiskKinoCatalog.parse("""{"docs":[],"hasNext":false,"next":"tail"}""").next)
    }

    @Test fun duplicatesFilteredPagesRetryAndCursorCycles() = runBlocking {
        val filters = Selection(setOf("Драма"))
        val calls = mutableListOf<String?>()
        val (drama, comedy, _, otherDrama) = SampleCatalog.movies
        val pool = MoviePool(MovieCatalog { selection, cursor ->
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
        val pool = MoviePool(MovieCatalog { _, cursor ->
            CatalogPage(SampleCatalog.movies, if (cursor == null) "last" else null)
        }, Selection())
        assertTrue(pool.nextBatch()!!.hasMore)
        assertNull(pool.nextBatch())
        assertNull(pool.nextBatch())
    }
}
