package com.niks0n.movieforevening.ui.filters

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isSelectable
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
import com.niks0n.movieforevening.testing.CatalogRule
import com.niks0n.movieforevening.testing.targetResources
import com.niks0n.movieforevening.testing.text
import com.niks0n.movieforevening.ui.text.MovieText
import org.junit.Rule
import org.junit.Test

class ExtraFiltersTest {
    @get:Rule(order = 0) val catalog = CatalogRule(online = false)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun click(label: String) {
        val node = compose.onNodeWithText(label)
        if (!node.isDisplayed()) node.performScrollTo()
        node.performClick()
    }

    private fun rating(name: String, score: Float) {
        compose.onNodeWithContentDescription(text(R.string.minimum_rating_accessibility, name)).performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(score) }
    }

    @Test fun collapsedSectionsReflectChangesAndKeepTheirSelection() {
        click(text(R.string.choose_solo))
        click(text(R.string.more_filters))
        val slider = compose.onNodeWithContentDescription(
            text(R.string.minimum_rating_accessibility, text(R.string.imdb))
        )
        slider.assertExists()
        rating(text(R.string.imdb), 7f)
        click(text(R.string.minimum_rating))
        slider.assertDoesNotExist()
        val threshold = MovieText(targetResources).threshold(7.0)
        compose.onNodeWithText(text(R.string.summary_imdb, threshold), substring = true).assertExists()
        compose.onNodeWithText(text(R.string.region_russia)).assertDoesNotExist()
        click(text(R.string.production_country))
        click(text(R.string.region_russia))
        click(text(R.string.production_country))
        compose.onNodeWithText(text(R.string.region_russia)).assertIsDisplayed()
        click(text(R.string.production_country))
        compose.onNode(hasText(text(R.string.region_russia)) and isSelectable()).assertIsSelected()
        click(text(R.string.reset))
        compose.onNodeWithText(text(R.string.region_russia)).assertIsNotSelected()
    }

    @Test fun regionSelectionAndReset() {
        click(text(R.string.choose_solo))
        click(text(R.string.more_filters))
        click(text(R.string.production_country))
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
        click(text(R.string.content_type))
        click(text(R.string.type_cartoon))
        rating(text(R.string.kinopoisk), 7.5f)
        rating(text(R.string.imdb), 7.0f)
        click(text(R.string.release_year))
        compose.onNodeWithText(text(R.string.year_from)).performScrollTo().performTextReplacement("2024")
        compose.onNodeWithText(text(R.string.year_to)).performScrollTo().performTextReplacement("2023")
        compose.onNodeWithText(text(R.string.apply)).assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.year_to)).performTextReplacement("2024")
        compose.onNodeWithText(text(R.string.year_to)).performImeAction()
        click(text(R.string.age_limit))
        click(text(R.string.age_value, 12))
        click(text(R.string.box_office))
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
        click(text(R.string.content_type))
        click(text(R.string.type_series))
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        click(text(R.string.more_filters))
        click(text(R.string.content_type))
        compose.onNode(hasText(text(R.string.type_movie)) and isSelectable()).assertIsSelected()
        click(text(R.string.type_series))
        click(text(R.string.apply))
        compose.onNodeWithText(text(R.string.series_time_hint)).performScrollTo().assertIsDisplayed()
        click(text(R.string.more_filters))
        click(text(R.string.content_type))
        compose.onNode(hasText(text(R.string.type_series)) and isSelectable()).assertIsSelected()
        click(text(R.string.reset))
        click(text(R.string.apply))
        compose.onNodeWithText(text(R.string.genre_mystery)).assertIsSelected()
        compose.onNodeWithText(text(R.string.type_movie) + text(R.string.meta_separator) +
            text(R.string.summary_kp, MovieText(targetResources).threshold(6.5))).assertIsDisplayed()
    }
}
