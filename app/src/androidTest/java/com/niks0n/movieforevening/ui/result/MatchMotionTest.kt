package com.niks0n.movieforevening.ui.result

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.testing.targetResources
import com.niks0n.movieforevening.testing.text
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.navigation.PageTransitions
import com.niks0n.movieforevening.ui.text.ProvideMovieText
import com.niks0n.movieforevening.ui.theme.MovieForEveningTheme
import org.junit.Rule
import org.junit.Test

class MatchMotionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun resultInterruptsWaitingAndRemainsUsable() {
        val movie = SampleCatalog(targetResources::getString).movies.first()
        val destination = mutableStateOf(Page.DECK)
        val home = { destination.value = Page.HOME }
        compose.setContent {
            MovieForEveningTheme {
                ProvideMovieText {
                    PageTransitions(destination.value, Page.HOME, home) { screen ->
                        if (screen == Page.MATCH) {
                            MatchScreen(movie, false, { destination.value = Page.DECK }, home)
                        } else Text(screen.name)
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { destination.value = Page.FINISHING }
        compose.mainClock.advanceTimeBy(64)
        compose.onNodeWithText("FINISHING").assertDoesNotExist()
        compose.runOnUiThread { destination.value = Page.MATCH }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText(text(R.string.match_title)).assertIsDisplayed()
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText(movie.title, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.details)).performClick()
        compose.onNodeWithText(movie.description).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.got_it)).performClick()
        compose.onNodeWithText(text(R.string.continue_picking)).performClick()
        compose.onNodeWithText("DECK").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.match_title)).assertDoesNotExist()
    }

    @Test fun quickBackDoesNotLeaveOverlappingScreens() {
        val destination = mutableStateOf(Page.HOME)
        compose.setContent {
            PageTransitions(destination.value, Page.HOME, { destination.value = Page.HOME }) {
                Text(it.name)
            }
        }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { destination.value = Page.FILTERS }
        compose.mainClock.advanceTimeBy(112)
        compose.runOnUiThread { destination.value = Page.HOME }
        compose.mainClock.advanceTimeBy(80)
        compose.runOnUiThread { destination.value = Page.CATALOG }
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("CATALOG").assertIsDisplayed()
        compose.onNodeWithText("FILTERS").assertDoesNotExist()
        compose.onNodeWithText("HOME").assertDoesNotExist()
    }
}
