package com.niks0n.movieforevening.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import com.niks0n.movieforevening.MainActivity
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.testing.CatalogRule
import com.niks0n.movieforevening.testing.text
import com.niks0n.movieforevening.ui.text.message
import org.junit.Rule
import org.junit.Test

class CatalogNoticeTest {
    @get:Rule(order = 0) val catalog = CatalogRule(online = false)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun item(id: Int) = compose.onNodeWithText(text(id))
    private val model get() = ViewModelProvider(compose.activity)[EveningViewModel::class.java]

    @Test fun noResultsKeepsFiltersAndExplainsHowToChangeThem() {
        item(R.string.choose_solo).performScrollTo().performClick()
        compose.runOnIdle {
            val selection = model.selection
            model.updateSelection(selection.copy(filters = selection.filters.copy(yearTo = 1901)))
        }
        item(R.string.demo_empty).assertIsDisplayed()
        item(R.string.start_picking).assertIsNotEnabled()
        // The demo can predict an empty pool. Exercise the same response after a search starts.
        compose.runOnIdle { model.start() }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(text(R.string.empty_selection_title)).fetchSemanticsNodes().isNotEmpty()
        }
        item(R.string.empty_selection_title).assertIsDisplayed()
        item(R.string.error_empty).performScrollTo().assertIsDisplayed()
        item(R.string.catalog_offline_title).assertDoesNotExist()
        item(R.string.return_to_previous).performScrollTo().performClick()
        item(R.string.demo_empty).assertIsDisplayed()
    }

    @Test fun networkFailureHasItsOwnMessageAndReturnsToSelection() {
        item(R.string.choose_solo).performScrollTo().performClick()
        compose.runOnIdle { model.fail(CatalogIssue.OFFLINE.message()) }
        item(R.string.catalog_offline_title).assertIsDisplayed()
        item(R.string.error_offline).performScrollTo().assertIsDisplayed()
        item(R.string.empty_selection_title).assertDoesNotExist()
        item(R.string.return_to_previous).performScrollTo().performClick()
        item(R.string.start_picking).assertIsDisplayed()
    }
}
