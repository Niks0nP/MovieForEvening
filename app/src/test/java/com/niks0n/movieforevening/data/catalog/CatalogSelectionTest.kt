package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.testCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSelectionTest {
    @Test fun filtersAndQuery() {
        val filter = Selection(setOf("Комедия"), 100)
        val query = PoiskKinoCatalog.urlFor(filter)
        assertTrue(query.contains("movieLength=65-100"))
        assertTrue(query.contains("genres.name=%D0%BA"))
        assertTrue(query.contains("selectFields=poster"))
        assertTrue(testCatalog.movies.filter(filter::allows).all { it.minutes <= 100 && "Комедия" in it.genres })
        assertTrue(testCatalog.movies.all(Movie::isValid))
    }

    @Test fun severalGenresMatchEitherWithDurationAndNoDuplicates() = runBlocking {
        val choice = Selection(setOf("Комедия", "Фантастика"), 120)
        val comedy = testCatalog.movies.first { it.art == "hotel" }
        val sciFi = testCatalog.movies.first { it.art == "arrival" }
        val both = testCatalog.movies.first { it.art == "truman" }
        val movies = testCatalog.load(choice, null).movies
        assertTrue(comedy in movies && sciFi in movies)
        assertEquals(1, movies.count { it.id == both.id })
        assertFalse(movies.any { it.minutes > 120 || it.art == "train" })
        assertTrue(choice.allows(sciFi.copy(genres = listOf("фантастика"))))
        val params = PoiskKinoCatalog.urlFor(choice).substringAfter('?').split('&')
            .filter { it.startsWith("genres.name=") }
            .map { java.net.URLDecoder.decode(it.substringAfter('='), "UTF-8") }
        assertEquals(listOf("комедия", "фантастика"), params.sorted())
    }

    @Test fun removingOneOrAllGenresKeepsDuration() {
        val initial = Selection(maxMinutes = 100)
        val two = initial.toggleGenre("Драма").toggleGenre("Комедия")
        val one = two.toggleGenre("Драма")
        assertEquals(setOf("Комедия"), one.genres)
        assertEquals(initial, one.toggleGenre("Комедия"))
        assertEquals(initial, two.toggleGenre(null))
        assertFalse(PoiskKinoCatalog.urlFor(two.toggleGenre(null)).contains("genres.name="))
    }

    @Test fun parsePoiskKinoWithoutAssumingCompleteResults() {
        val good = """{"id":123,"name":"Кино","year":2024,"movieLength":107,"genres":[{"name":"драма"}],"rating":{"kp":7.8},"poster":{"url":"https://example.org/a.jpg"}}"""
        val page = PoiskKinoCatalog.parse("""{"docs":[null,{"name":null},$good,$good],"next":"abc","hasNext":true}""")
        assertEquals("abc", page.next)
        val movies = page.movies
        assertEquals(1, movies.size)
        assertEquals("kp:123", movies.single().id)
        assertEquals("Драма", movies.single().genres.first())
        assertEquals("https://example.org/a.jpg", movies.single().poster)
        assertEquals(7.8, movies.single().rating!!, 0.001)
        assertTrue(PoiskKinoCatalog.parse("""{"docs":[]}""").movies.isEmpty())
    }
}
