package com.niks0n.movieforevening.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.SeriesInfo
import com.niks0n.movieforevening.model.SeriesStatus
import com.niks0n.movieforevening.testing.text
import com.niks0n.movieforevening.testing.targetResources
import com.niks0n.movieforevening.ui.components.MovieDetailsContent
import com.niks0n.movieforevening.ui.text.ProvideMovieText
import org.junit.Rule
import org.junit.Test

class SeriesDetailsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showSeasonsYearsAndStatus() {
        val show = Movie("tmdb:tv:1", "Series", 2024, 24, listOf("Комедия"), "Test",
            type = ContentType.ANIME_SERIES, isSeries = true,
            series = SeriesInfo(2, 20, SeriesStatus.ENDED, 2025, miniSeries = true))
        compose.setContent { ProvideMovieText { MovieDetailsContent(show) {} } }
        for (label in listOf(targetResources.getQuantityString(R.plurals.season_count, 2, 2),
            targetResources.getQuantityString(R.plurals.episode_count, 20, 20), text(R.string.mini_series),
            text(R.string.type_anime_series), text(R.string.series_ended), text(R.string.summary_years, 2024, 2025))) {
            compose.onNodeWithText(label, substring = true).performScrollTo().assertIsDisplayed()
        }
    }
}
