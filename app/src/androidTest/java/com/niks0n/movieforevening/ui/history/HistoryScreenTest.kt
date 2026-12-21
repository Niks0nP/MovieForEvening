package com.niks0n.movieforevening.ui.history

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.memory.MemoryCache
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.data.local.SavedDetails
import com.niks0n.movieforevening.data.local.SavedPosters
import com.niks0n.movieforevening.model.Credit
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.RelatedTitle
import com.niks0n.movieforevening.model.TitleDetails
import com.niks0n.movieforevening.model.TitleInfo
import com.niks0n.movieforevening.testing.targetResources
import com.niks0n.movieforevening.testing.text
import com.niks0n.movieforevening.ui.artwork.LocalSavedPosters
import com.niks0n.movieforevening.ui.text.ProvideMovieText
import com.niks0n.movieforevening.ui.theme.MovieForEveningTheme
import com.niks0n.movieforevening.ui.theme.appColors
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HistoryScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val movies = SampleCatalog(targetResources::getString).movies
    private val removals = mutableListOf<Set<String>>()
    private fun item(id: Int) = compose.onNodeWithText(text(id))
    private fun icon(id: Int) = compose.onNodeWithContentDescription(text(id))

    @Test fun savedDetailsShowOnlyImdbAndCanPreviewASequel() {
        val context = compose.activity.applicationContext
        val movie = Movie("tmdb:101", "Dune", 2021, 155, emptyList(), "Story", rating = 9.3, imdbRating = 8.0)
        val sequel = RelatedTitle("tmdb:102", "Dune II", 2024, null)
        val store = SavedDetails(context, SavedPosters(context)) { id, _ ->
            if (id == movie.id) {
                val info = TitleInfo(
                    imdbVotes = 42,
                    budgetUsd = 165000000,
                    directors = listOf(Credit("Denis Villeneuve")),
                    cast = listOf(Credit("Timothée Chalamet", character = "Paul")),
                    related = listOf(sequel),
                )
                TitleDetails(movie, listOf("US"), info)
            } else {
                TitleDetails(movie.copy(id = id, title = sequel.title, description = "Second story"), emptyList(), TitleInfo())
            }
        }
        openHistory(listOf(movie), store = store)
        compose.onNodeWithText(movie.title).performClick()
        fun waitFor(value: String) = compose.waitUntil(5_000) {
            compose.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty()
        }
        waitFor("Denis Villeneuve")
        compose.onNodeWithText("IMDb", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.score_kp, ""), substring = true).assertDoesNotExist()
        item(R.string.details_budget).assertExists()
        compose.onNodeWithText("Paul").assertExists()
        item(R.string.got_it).performScrollTo()
        compose.onNodeWithText(sequel.title).assertIsDisplayed().performClick()
        waitFor("Second story")
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor("Story")
        assertEquals(0, removals.size)
    }

    private fun openHistory(
        initial: List<Movie>,
        dark: Boolean = false,
        posters: Map<String, File> = emptyMap(),
        store: SavedDetails? = null,
    ) {
        var saved by mutableStateOf(initial)
        compose.setContent {
            CompositionLocalProvider(LocalSavedPosters provides posters) {
                MovieForEveningTheme(darkTheme = dark) {
                    ProvideMovieText {
                        Surface(color = appColors.background) {
                            HistoryScreen(
                                history = saved,
                                savedDetails = store,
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
    }

    @Test fun historyLoadsPrivateFileAndShowsSavedDescription() {
        val context = compose.activity.applicationContext
        val file = File.createTempFile("poster", ".jpg", context.cacheDir)
        val key = MemoryCache.Key(file.absolutePath)
        val url = "https://offline.invalid/poster.jpg"
        val movie = Movie("local", "Test", 2024, 110, emptyList(), "Offline description", poster = url)
        try {
            file.outputStream().use {
                Bitmap.createBitmap(100, 150, Bitmap.Config.ARGB_8888)
                    .compress(Bitmap.CompressFormat.JPEG, 90, it)
            }
            openHistory(listOf(movie), posters = mapOf(url to file))
            compose.waitUntil(5_000) { context.imageLoader.memoryCache?.get(key) != null }
            compose.onNodeWithText(movie.title).performClick()
            compose.onNodeWithText(movie.description).assertExists()
        } finally {
            context.imageLoader.memoryCache?.remove(key)
            file.delete()
        }
    }

    @Test fun removalOnlyAffectsCheckedTitlesInOneOperation() {
        openHistory(movies.take(3), dark = true)
        icon(R.string.select_for_removal).performClick()
        item(R.string.remove_selected).assertIsNotEnabled()
        val first = compose.onNodeWithText(movies[0].title)
        val second = compose.onNodeWithText(movies[1].title)
        first.performClick().assertIsOn()
        second.performClick().assertIsOn()
        first.assertIsOn()
        assertEquals(0, removals.size)

        item(R.string.remove_selected).performClick()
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
        item(R.string.nothing_saved).assertExists()
        icon(R.string.select_for_removal).assertDoesNotExist()
        assertEquals(listOf(movies.map(Movie::id).toSet()), removals)
    }

    @Test fun backCancelsSelectionAndBookmarkStillRemovesOneTitle() {
        openHistory(movies.take(1))
        icon(R.string.select_for_removal).performClick()
        item(R.string.select_all).performClick()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        icon(R.string.select_for_removal).performClick()
        item(R.string.remove_selected).assertIsNotEnabled()
        icon(R.string.back).performClick()
        assertEquals(0, removals.size)
        icon(R.string.unsave).performClick()
        item(R.string.nothing_saved).assertExists()
        assertEquals(listOf(setOf(movies.first().id)), removals)
    }
}
