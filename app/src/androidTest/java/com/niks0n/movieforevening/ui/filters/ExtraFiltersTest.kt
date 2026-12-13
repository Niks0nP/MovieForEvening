package com.niks0n.movieforevening.ui.filters

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.niks0n.movieforevening.MainActivity
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.ProductionCountries
import com.niks0n.movieforevening.model.ProductionRegion
import com.niks0n.movieforevening.testing.targetResources
import com.niks0n.movieforevening.testing.text
import com.niks0n.movieforevening.ui.text.MovieText
import org.junit.Rule
import org.junit.Test

class ExtraFiltersTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun click(label: String) {
        val node = compose.onNodeWithText(label)
        if (!node.isDisplayed()) node.performScrollTo()
        node.performClick()
    }

    private fun rating(name: String, score: Float) {
        compose.onNodeWithContentDescription(text(R.string.minimum_rating_accessibility, name)).performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(score) }
    }

    @Test fun regionSelectionAndReset() {
        check(ProductionCountries.region("Япония") == ProductionRegion.ASIA)
        click(text(R.string.choose_solo))
        click(text(R.string.more_filters))
        click(text(R.string.region_russia))
        click(text(R.string.region_south_america))
        compose.onNodeWithText(text(R.string.demo_results, 4, 25)).assertIsDisplayed()
        click(text(R.string.region_any))
        compose.onNodeWithText(text(R.string.region_russia)).assertIsNotSelected()
        click(text(R.string.region_russia))
        click(text(R.string.apply))
        compose.onNodeWithText(text(R.string.region_russia), substring = true).assertIsDisplayed()
        click(text(R.string.start_picking))
        compose.waitUntil(5000) {
            compose.onAllNodesWithText(text(R.string.deck_position, 1, 2)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(text(R.string.details)).performClick()
        compose.onNodeWithText(text(R.string.region_russia)).assertIsDisplayed()
    }

    @Test fun allSixFiltersAndDetailsAgree() {
        click(text(R.string.choose_solo))
        click(text(R.string.more_filters))
        click(text(R.string.type_cartoon))
        rating(text(R.string.kinopoisk), 7.5f)
        rating(text(R.string.imdb), 7.0f)
        compose.onNodeWithText(text(R.string.year_from)).performScrollTo().performTextReplacement("2024")
        compose.onNodeWithText(text(R.string.year_to)).performScrollTo().performTextReplacement("2023")
        compose.onNodeWithText(text(R.string.apply)).assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.year_to)).performTextReplacement("2024")
        compose.onNodeWithText(text(R.string.year_to)).performImeAction()
        click(text(R.string.age_value, 12))
        click(text(R.string.gross_billion))
        compose.onNodeWithText(text(R.string.demo_results, 1, 25)).assertIsDisplayed()
        click(text(R.string.apply))
        click(text(R.string.start_picking))
        compose.waitUntil(5000) { compose.onAllNodesWithText(text(R.string.deck_position, 1, 1)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(text(R.string.sample_emotions_title)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.details)).performClick()
        compose.onNodeWithText(text(R.string.worldwide_gross, "").substringBefore("·").trim(), substring = true).assertIsDisplayed()
    }

    @Test fun roomBackCancelsChangesAndResetKeepsGenre() {
        click(text(R.string.create_room))
        click(text(R.string.genre_mystery))
        click(text(R.string.more_filters))
        click(text(R.string.type_series))
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        click(text(R.string.more_filters))
        compose.onNodeWithText(text(R.string.type_movie)).assertIsSelected()
        click(text(R.string.type_series))
        click(text(R.string.apply))
        compose.onNodeWithText(text(R.string.series_time_hint)).performScrollTo().assertIsDisplayed()
        click(text(R.string.more_filters))
        compose.onNodeWithText(text(R.string.type_series)).assertIsSelected()
        click(text(R.string.reset))
        click(text(R.string.apply))
        compose.onNodeWithText(text(R.string.genre_mystery)).assertIsSelected()
        compose.onNodeWithText(text(R.string.type_movie) + text(R.string.meta_separator) +
            text(R.string.summary_kp, MovieText(targetResources).threshold(6.5))).assertIsDisplayed()
    }
}
