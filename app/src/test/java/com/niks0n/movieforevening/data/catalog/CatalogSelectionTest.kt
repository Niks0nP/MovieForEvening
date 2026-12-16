package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.serverCatalog
import com.niks0n.movieforevening.testing.testCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSelectionTest {
    @Test fun onlineCardsDoNotReadDemoResources() {
        val samples = SampleCatalog { error("Unexpected demo resource lookup") }
        val movie = Movie("tmdb:123", "Example", 2024, 95, listOf("Drama"), "Description")
        assertEquals(movie, samples.localized(movie))
    }

    @Test fun filtersAndQuery() {
        val filter = Selection(setOf("Комедия"), 100)
        val query = serverCatalog.request(filter, null)
        assertEquals(65, query["minMinutes"].asInt)
        assertEquals(100, query["maxMinutes"].asInt)
        assertEquals("comedy", query.getAsJsonArray("genres").single().asString)
        assertEquals(40, query["limit"].asInt)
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
        val params = serverCatalog.request(choice, null).getAsJsonArray("genres").map { it.asString }
        assertEquals(listOf("comedy", "sci-fi"), params)
    }

    @Test fun removingOneOrAllGenresKeepsDuration() {
        val initial = Selection(maxMinutes = 100)
        val two = initial.toggleGenre("Драма").toggleGenre("Комедия")
        val one = two.toggleGenre("Драма")
        assertEquals(setOf("Комедия"), one.genres)
        assertEquals(initial, one.toggleGenre("Комедия"))
        assertEquals(initial, two.toggleGenre(null))
        assertFalse(serverCatalog.request(two.toggleGenre(null), null).has("genres"))
    }

    @Test fun incompleteAndDuplicateCardsDoNotHideValidResults() {
        val good = """{"id":"demo:123","title":"Кино","year":2024,"minutes":107,"type":"movie",
            "genres":["Драма"],"imdbRating":7.8,"poster":"https://example.org/a.jpg"}"""
        val json = """{"movies":[null,{"title":null},$good,$good],"nextCursor":"abc","hasMore":true}"""
        val page = CloudflareResponse.parse(json.reader())
        assertEquals("abc", page.next)
        val movie = page.movies.single()
        assertEquals("demo:123", movie.id)
        assertEquals("Драма", movie.genres.first())
        assertEquals("https://example.org/a.jpg", movie.poster)
        assertEquals(7.8, movie.imdbRating!!, 0.001)
        assertTrue(Selection().allows(movie))
        assertFalse(movie.testData)
        assertTrue(CloudflareResponse.parse("""{"movies":[]}""".reader()).movies.isEmpty())
    }

    @Test fun invalidResponseIsDifferentFromEmptyResults() {
        for (invalid in listOf("Hello World!", "{}", """{"movies":[{}]}""", """{"movies":[],"hasMore":true}""")) {
            val error = runCatching { CloudflareResponse.parse(invalid.reader()) }.exceptionOrNull()
            assertTrue(invalid, error is CatalogError && error.issue == CatalogIssue.CATALOG_RESPONSE)
        }
    }
}
