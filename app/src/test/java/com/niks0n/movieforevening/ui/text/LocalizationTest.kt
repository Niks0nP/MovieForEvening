package com.niks0n.movieforevening.ui.text

import com.niks0n.movieforevening.data.catalog.CloudflareResponse
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.catalog
import com.niks0n.movieforevening.testing.defaults
import com.niks0n.movieforevening.testing.russian
import com.niks0n.movieforevening.testing.serverCatalog
import com.niks0n.movieforevening.testing.testCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationTest {
    @Test fun translationsAndFormatArgumentsMatch() {
        val translated = defaults.keys.filterNot { it.startsWith("api_genre_") }.toSet()
        assertEquals(translated, russian.keys)
        val placeholder = Regex("""%[0-9]+[$][ds]""")
        fun arguments(value: String) = placeholder.findAll(value).map { it.value }.sorted().toList()
        for (name in translated) {
            assertTrue(name, russian.getValue(name).isNotBlank() && defaults.getValue(name).isNotBlank())
            assertEquals(name, arguments(defaults.getValue(name)), arguments(russian.getValue(name)))
        }
    }

    @Test fun demoUsesStableIdsAndGenreKeysInBothLanguages() {
        val english = catalog(defaults)
        assertEquals(testCatalog.movies.map(Movie::id), english.movies.map(Movie::id))
        for (movie in testCatalog.movies) {
            val localized = english.localized(movie)
            assertNotEquals(movie.description, localized.description)
            assertNotEquals(movie.title, localized.title)
            assertEquals(movie.copy(title = localized.title, description = localized.description), localized)
            assertEquals(movie, testCatalog.localized(localized))
        }
        val selection = Selection(setOf("Драма"))
        assertEquals(testCatalog.movies.filter(selection::allows).map(Movie::id),
            english.movies.filter(selection::allows).map(Movie::id))
        assertEquals("ru", serverCatalog.request(selection, null)["language"].asString)
    }

    @Test fun catalogKeepsBothTitlesAndUsesOriginalIfEnglishIsMissing() {
        val json = """{"movies":[{"id":"a","title":"Начало","englishTitle":"Inception","type":"movie","year":2010,"minutes":148},
            {"id":"b","title":"Фильм","type":"movie","year":2010,"minutes":91}]}"""
        val (both, fallback) = CloudflareResponse.parse(json.reader()).movies
        assertEquals("Начало", both.title)
        assertEquals("Inception", both.englishTitle)
        assertEquals("Фильм", fallback.title)
        assertNull(fallback.englishTitle)
    }
}
