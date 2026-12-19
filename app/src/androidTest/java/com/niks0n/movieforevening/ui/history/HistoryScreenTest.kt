package com.niks0n.movieforevening.ui.history

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.testing.targetResources
import com.niks0n.movieforevening.testing.text
import com.niks0n.movieforevening.ui.text.ProvideMovieText
import com.niks0n.movieforevening.ui.theme.MovieForEveningTheme
import com.niks0n.movieforevening.ui.theme.appColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HistoryScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val movies = SampleCatalog(targetResources::getString).movies
    private val removals = mutableListOf<Set<String>>()
    private fun item(id: Int) = compose.onNodeWithText(text(id))
    private fun icon(id: Int) = compose.onNodeWithContentDescription(text(id))

    private fun openHistory(initial: List<Movie>, dark: Boolean = false) {
        var saved by mutableStateOf(initial)
        compose.setContent {
            MovieForEveningTheme(darkTheme = dark) {
                ProvideMovieText {
                    Surface(color = appColors.background) {
                        HistoryScreen(
                            history = saved,
                            onForget = { ids ->
                                removals.add(ids)
                                saved = saved.filterNot { it.id in ids }
                            },
                            onBack = { error("Back should only cancel selection") },
                            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        )
                    }
                }
            }
        }
    }

    @Test fun cancelKeepsSelectionAndConfirmRemovesOnlyCheckedTitles() {
        openHistory(movies.take(3), dark = true)
        icon(R.string.select_for_removal).performClick()
        item(R.string.remove_selected).assertIsNotEnabled()
        val first = compose.onNodeWithText(movies[0].title)
        val second = compose.onNodeWithText(movies[1].title)
        first.performClick().assertIsOn()
        second.performClick().assertIsOn()
        item(R.string.remove_selected).performClick()
        item(R.string.cancel).performClick()
        first.assertIsOn()
        second.assertIsOn()
        assertEquals(0, removals.size)

        item(R.string.remove_selected).performClick()
        item(R.string.delete).performClick()
        item(R.string.saved_titles).assertExists()
        assertEquals(listOf(setOf(movies[0].id, movies[1].id)), removals)
        first.assertDoesNotExist()
        second.assertDoesNotExist()
        compose.onNodeWithText(movies[2].title).assertExists()
    }

    @Test fun selectAllIncludesOffscreenTitlesAndCanBeCleared() {
        openHistory(movies)
        icon(R.string.select_for_removal).performClick()
        item(R.string.select_all).performClick()
        compose.onNodeWithText(text(R.string.selected_count, movies.size, movies.size)).assertExists()
        item(R.string.deselect_all).performClick()
        item(R.string.remove_selected).assertIsNotEnabled()
        item(R.string.select_all).performClick()
        compose.onNodeWithText(movies.first().title).performClick().assertIsOff()
        item(R.string.select_all).performClick()
        item(R.string.remove_selected).performClick()
        item(R.string.delete).performClick()
        item(R.string.nothing_saved).assertExists()
        icon(R.string.select_for_removal).assertDoesNotExist()
        assertEquals(listOf(movies.map(Movie::id).toSet()), removals)
    }

    @Test fun backCancelsSelectionAndBookmarkStillRemovesOneTitleAfterConfirmation() {
        openHistory(movies.take(1))
        icon(R.string.select_for_removal).performClick()
        item(R.string.select_all).performClick()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        icon(R.string.select_for_removal).performClick()
        item(R.string.remove_selected).assertIsNotEnabled()
        icon(R.string.back).performClick()
        icon(R.string.unsave).performClick()
        item(R.string.cancel).performClick()
        icon(R.string.unsave).performClick()
        item(R.string.delete).performClick()
        item(R.string.nothing_saved).assertExists()
        assertEquals(listOf(setOf(movies.first().id)), removals)
    }
}
