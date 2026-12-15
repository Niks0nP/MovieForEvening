package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.testing.defaults
import com.niks0n.movieforevening.testing.russian
import com.niks0n.movieforevening.testing.stringLookup
import com.niks0n.movieforevening.testing.testCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodPresetsTest {
    private val presets = MoodPresets(stringLookup(defaults + russian))
    private val regular = Mood.entries - Mood.SURPRISE

    @Test fun demoPoolsMatchTheirPreviewsAcrossAllBatches() = runBlocking {
        val expected = mapOf(
            Mood.LAUGH to setOf("hotel", "sea", "moon", "paris"),
            Mood.PUZZLE to setOf("space", "arrival", "train", "mars", "dream", "island", "rope", "gravity"),
            Mood.ROMANCE to setOf("jazz", "sea", "sunrise", "moon", "paris"),
            Mood.THRILLS to setOf("dream", "island", "rope", "gravity", "parasite"),
            Mood.RELAX to setOf("hotel", "moon", "paris"),
            Mood.CRY to setOf("space", "arrival", "sunrise"),
        )
        for (mood in Mood.entries) {
            val selection = presets.choose(mood).selection
            val preview = testCatalog.movies.filter(selection::allows).map { it.id.removePrefix("sample:") }
            val pool = MoviePool(testCatalog, selection)
            val actual = mutableListOf<String>()
            while (true) {
                val batch = pool.nextBatch() ?: break
                actual += batch.movies.map { it.id.removePrefix("sample:") }
            }
            assertTrue(mood.name, actual.isNotEmpty())
            assertEquals(mood.name, preview.sorted(), actual.sorted())
            if (mood != Mood.SURPRISE) assertEquals(mood.name, expected.getValue(mood), actual.toSet())
        }
    }

    @Test fun surpriseUsesOneCompletePresetAndKeepsItsOwnLabel() {
        val choice = presets.choose(Mood.SURPRISE)
        assertEquals(Mood.SURPRISE, choice.mood)
        assertTrue(regular.any { presets.choose(it).selection == choice.selection })
    }

    @Test fun onlineMoodsSendOnlyMoodLanguageAndPaging() {
        val english = MoodPresets(stringLookup(defaults))
        for (mood in Mood.entries) {
            val selection = presets.choose(mood).selection
            if (mood != Mood.SURPRISE) assertEquals(selection, english.choose(mood).selection)
            for (language in listOf("en", "ru")) {
                val query = CloudflareCatalog(stringLookup(defaults), language, mood).request(selection, "next")
                assertEquals(setOf("mood", "language", "limit", "cursor"), query.keySet())
                assertEquals(language, query["language"].asString)
                assertEquals(mood.name.lowercase(), query["mood"].asString)
                assertEquals("next", query["cursor"].asString)
            }
        }
    }

    @Test fun demoRulesRejectConflictingGenresEvenOnLaterPages() = runBlocking {
        val movie = testCatalog.movies.first { it.id == "sample:hotel" }
        val selection = presets.choose(Mood.RELAX).selection
        assertFalse(selection.allows(movie.copy(type = ContentType.SERIES)))
        assertFalse(selection.allows(movie.copy(rating = 6.4)))
        assertFalse(selection.allows(movie.copy(minutes = 121)))
        val catalog = MovieCatalog { _, cursor ->
            if (cursor == null) CatalogPage(listOf(movie.copy(genres = listOf("комедия", "УЖАСЫ"))), "next")
            else CatalogPage(listOf(movie, movie.copy(id = "crime", genres = listOf("фэнтези", "криминал"))))
        }
        assertEquals(listOf(movie), MoviePool(catalog, selection).nextBatch()!!.movies)
    }
}
