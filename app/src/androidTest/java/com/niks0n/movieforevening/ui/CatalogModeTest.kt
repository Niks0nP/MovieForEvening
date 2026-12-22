package com.niks0n.movieforevening.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.niks0n.movieforevening.MainActivity
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.local.LocalStore
import com.niks0n.movieforevening.testing.CatalogRule
import com.niks0n.movieforevening.testing.text
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class CatalogModeTest {
    @get:Rule(order = 0) val catalog = CatalogRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun item(id: Int) = compose.onNodeWithText(text(id))

    @Test fun liveCompletedSeriesShowsItsDetails() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("glyanemLive") == "true")
        item(R.string.choose_solo).performScrollTo().performClick()
        item(R.string.more_filters).performScrollTo().performClick()
        item(R.string.content_type).performScrollTo().performClick()
        item(R.string.type_series).performScrollTo().performClick()
        item(R.string.completed_only).performScrollTo().performClick()
        item(R.string.mini_series_only).performScrollTo().performClick()
        item(R.string.apply).performClick()
        item(R.string.start_picking).performClick()
        val status = text(R.string.series_ended)
        compose.waitUntil(25_000) {
            compose.onAllNodesWithText(status, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(text(R.string.details)).performClick()
        compose.onNodeWithText(text(R.string.mini_series), substring = true).performScrollTo().assertIsDisplayed()
        item(R.string.got_it).performScrollTo().performClick()
    }

    @Test fun startWithoutSetupLoadsFirstServerDeck() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("glyanemLive") == "true")
        item(R.string.choose_solo).performScrollTo().performClick()
        item(R.string.catalog_online_status).assertDoesNotExist()
        item(R.string.start_picking).performClick()
        val first = text(R.string.deck_position, 1, 40)
        compose.waitUntil(25_000) {
            compose.onAllNodesWithText(first).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(first).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.details)).performClick()
        compose.onNodeWithText(text(R.string.imdb), substring = true).assertExists()
        item(R.string.got_it).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription(text(R.string.skip)).performClick()
        compose.onNodeWithText(text(R.string.deck_position, 2, 40)).assertIsDisplayed()
    }

    @Test fun liveMoodIgnoresManualRegionAndShowsRealMovies() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("glyanemLive") == "true")
        item(R.string.choose_solo).performScrollTo().performClick()
        item(R.string.more_filters).performScrollTo().performClick()
        item(R.string.production_country).performScrollTo().performClick()
        item(R.string.region_russia).performScrollTo().performClick()
        item(R.string.apply).performClick()
        item(R.string.pick_by_mood).performScrollTo().performClick()
        item(R.string.mood_cry).performScrollTo().performClick()
        item(R.string.start_picking).performClick()
        val first = text(R.string.deck_position, 1, 40)
        compose.waitUntil(25_000) {
            compose.onAllNodesWithText(first).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(first).assertIsDisplayed()
        item(R.string.server_test).assertDoesNotExist()
    }

    @Test fun onlineIsDefaultAndManualChoiceIsSaved() {
        val store = LocalStore(compose.activity)
        assertTrue(store.online)
        compose.onNodeWithContentDescription(text(R.string.catalog_settings)).performClick()
        item(R.string.catalog_online_status).assertIsSelected()
        item(R.string.demo_catalog).performClick()
        item(R.string.choose_solo).performScrollTo().performClick()
        assertFalse(store.online)
        compose.onNodeWithText(text(R.string.demo_preview, 20, 25)).performClick()
        item(R.string.demo_catalog).assertIsSelected()
        item(R.string.catalog_online_status).performClick()
        item(R.string.catalog_online_status).assertDoesNotExist()
        item(R.string.genres).assertIsDisplayed()
        item(R.string.duration).performScrollTo().assertIsDisplayed()
        assertTrue(store.online)
        item(R.string.more_filters).performScrollTo().performClick()
        item(R.string.content_type).performScrollTo().performClick()
        compose.onNode(hasText(text(R.string.type_movie)) and isSelectable()).assertIsSelected()
        item(R.string.type_series).performScrollTo().performClick()
        item(R.string.completed_only).performScrollTo().performClick().assertIsSelected()
        item(R.string.box_office).assertDoesNotExist()
        item(R.string.series_start_year).assertExists()
        item(R.string.type_animated_series).assertExists()
        item(R.string.type_anime_series).assertExists()
        item(R.string.type_movie).performScrollTo().performClick()
        item(R.string.box_office).assertExists()
        item(R.string.release_year).assertExists()
        item(R.string.completed_only).assertDoesNotExist()
        item(R.string.kinopoisk).assertDoesNotExist()
        item(R.string.imdb_rating).assertExists()
        compose.onNodeWithContentDescription(text(R.string.minimum_rating_accessibility, text(R.string.imdb))).assertExists()
        item(R.string.type_any).performScrollTo().performClick()
        item(R.string.apply).performClick()
        item(R.string.time_any).performScrollTo().performClick().assertIsSelected()
    }
}
