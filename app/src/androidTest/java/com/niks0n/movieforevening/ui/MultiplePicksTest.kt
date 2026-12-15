package com.niks0n.movieforevening.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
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

class MultiplePicksTest {
    @get:Rule(order = 0) val catalog = CatalogRule(online = false)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun click(label: String) {
        val button = compose.onNodeWithText(label)
        if (!button.isDisplayed()) button.performScrollTo()
        button.performClick()
    }
    private fun vote(yes: Boolean) {
        compose.onNodeWithContentDescription(if (yes) text(R.string.like) else text(R.string.skip)).performClick()
        compose.waitForIdle()
    }

    @Test fun homeShortcutsOpenCatalogAndHistory() {
        compose.onNodeWithContentDescription(text(R.string.catalog_settings)).performClick()
        compose.onNodeWithText(text(R.string.catalog)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithContentDescription(text(R.string.saved_titles)).performClick()
        compose.onNodeWithText(text(R.string.saved_titles)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.onNodeWithText(text(R.string.create_room)).assertIsDisplayed()
    }

    @Test fun continueAndReloadKeepPicksUntilEnd() {
        click(text(R.string.choose_solo))
        click(text(R.string.start_picking))
        compose.waitUntil(5000) { compose.onAllNodesWithText(text(R.string.deck_position, 1, 5)).fetchSemanticsNodes().isNotEmpty() }
        vote(true)
        click(text(R.string.continue_picking))
        compose.onNodeWithText(text(R.string.deck_position, 2, 5)).assertIsDisplayed()
        repeat(3) { vote(false) }
        vote(true)
        click(text(R.string.view_results))
        compose.onNodeWithText("2").assertIsDisplayed()
        click(text(R.string.load_more))
        compose.onNodeWithText(text(R.string.deck_position, 1, 5)).assertIsDisplayed()
        vote(true)
        click(text(R.string.continue_picking))
        repeat(4) { vote(false) }
        compose.onNodeWithText("3").assertIsDisplayed()
        repeat(2) {
            click(text(R.string.load_more))
            repeat(5) { vote(false) }
        }
        compose.onNodeWithText(text(R.string.load_more)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.reviewed_count, 20)).assertIsDisplayed()
        compose.onNodeWithText("3").assertIsDisplayed()
        click(text(R.string.finish_picking))
        compose.onNodeWithText(text(R.string.create_room)).assertExists()
    }
}
