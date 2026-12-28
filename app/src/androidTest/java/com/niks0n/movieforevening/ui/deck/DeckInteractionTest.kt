package com.niks0n.movieforevening.ui.deck

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.testing.targetResources
import com.niks0n.movieforevening.testing.text
import com.niks0n.movieforevening.ui.text.ProvideMovieText
import com.niks0n.movieforevening.ui.theme.MovieForEveningTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DeckInteractionTest {
    @get:Rule val compose = createComposeRule()

    private val movies by lazy { SampleCatalog(targetResources::getString).movies.take(3) }
    private val votes = mutableListOf<Pair<String, Boolean>>()

    private fun showDeck() {
        val position = mutableIntStateOf(0)
        compose.setContent {
            MovieForEveningTheme {
                ProvideMovieText {
                    Box(Modifier.fillMaxSize()) {
                        DeckScreen(
                            movies, position.intValue, active = true, solo = true, demo = true,
                            onSwipe = { id, like ->
                                votes += id to like
                                position.intValue++
                            },
                            onBack = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    private fun card(index: Int) = compose.onNodeWithText(movies[index].title)

    @Test fun dragFollowsBothAxesAndCancelBeyondThresholdDoesNotVote() {
        showDeck()
        val first = card(0)
        val start = first.fetchSemanticsNode().boundsInRoot
        first.performTouchInput {
            down(center)
            moveBy(Offset(width * .32f, height * .16f))
        }
        val moved = first.fetchSemanticsNode().boundsInRoot
        assertTrue(moved.center.x > start.center.x + start.width * .1f)
        assertTrue(moved.center.y > start.center.y + start.height * .05f)

        first.performTouchInput { cancel() }
        assertEquals(start, first.fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { assertTrue(votes.isEmpty()) }
    }

    @Test fun verticalReleaseReturnsAndDiagonalSwipesVoteByHorizontalDirection() {
        showDeck()
        val first = card(0)
        val start = first.fetchSemanticsNode().boundsInRoot
        first.performTouchInput { swipe(center, center - Offset(0f, height * .33f), 250) }
        assertEquals(start, first.fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { assertTrue(votes.isEmpty()) }
        first.performTouchInput { swipe(center, center + Offset(width * .38f, -height * .2f), 250) }
        card(1).performTouchInput { swipe(center, center + Offset(-width * .38f, height * .2f), 250) }
        card(2).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(movies[0].id to true, movies[1].id to false), votes) }
    }

    @Test fun dragCancelTapAndPromotionKeepTheCorrectMovie() {
        showDeck()
        card(0).performTouchInput { swipe(center, center + Offset(width * .12f, 0f), 180) }
        card(0).assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, votes.size) }

        card(0).performTouchInput { click() }
        compose.onNodeWithText(movies.first().description).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.got_it)).performClick()
        card(0).performTouchInput { swipeLeft() }
        card(1).performTouchInput { click() }
        compose.onNodeWithText(movies[1].description).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.got_it)).performClick()
        card(1).performTouchInput { swipeRight() }
        card(2).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(movies[0].id to false, movies[1].id to true), votes) }
    }
}
