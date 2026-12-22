package com.niks0n.movieforevening.ui.filters

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.niks0n.movieforevening.MainActivity
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.testing.CatalogRule
import com.niks0n.movieforevening.testing.text
import org.junit.Rule
import org.junit.Test

class MoodScreenTest {
    @get:Rule(order = 0) val catalog = CatalogRule(online = false)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun item(id: Int) = compose.onNodeWithText(text(id))

    @Test fun roomRequiresExactlyOneMoodAndBackRestoresTheManualChoice() {
        item(R.string.create_room).performScrollTo().performClick()
        item(R.string.genre_comedy).performScrollTo().performClick()
        item(R.string.pick_by_mood).performScrollTo().performClick()
        item(R.string.get_code).assertIsNotEnabled()
        val moods = listOf(
            R.string.mood_laugh, R.string.mood_puzzle, R.string.mood_romance, R.string.mood_thrills,
            R.string.mood_relax, R.string.mood_cry, R.string.mood_surprise,
        )
        for ((index, id) in moods.withIndex()) {
            item(id).performScrollTo().performClick()
            item(id).assertIsSelected()
            if (index > 0) item(moods[index - 1]).assertIsNotSelected()
            item(R.string.get_code).assertIsEnabled()
        }
        item(R.string.mood_surprise).performClick().assertIsSelected()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        item(R.string.genre_comedy).assertIsSelected()
        compose.onNodeWithText(text(R.string.demo_preview, 6, 25)).assertExists()
    }

    @Test fun soloUsesOnlyTheLastMoodEvenWithConflictingManualFilters() {
        item(R.string.choose_solo).performScrollTo().performClick()
        item(R.string.genre_comedy).performScrollTo().performClick()
        item(R.string.more_filters).performScrollTo().performClick()
        item(R.string.production_country).performScrollTo().performClick()
        item(R.string.region_russia).performScrollTo().performClick()
        item(R.string.apply).performClick()
        item(R.string.start_picking).assertIsNotEnabled()
        item(R.string.pick_by_mood).performScrollTo().performClick()
        item(R.string.mood_laugh).performScrollTo().performClick()
        item(R.string.mood_cry).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.demo_preview, 3, 25)).assertExists()
        item(R.string.start_picking).performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText(text(R.string.deck_position, 1, 3)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
