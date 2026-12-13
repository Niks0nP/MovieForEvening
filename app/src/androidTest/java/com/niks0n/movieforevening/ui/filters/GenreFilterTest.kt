package com.niks0n.movieforevening.ui.filters

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.niks0n.movieforevening.MainActivity
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.testing.text
import org.junit.Rule
import org.junit.Test

class GenreFilterTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun roomAndSoloAllowIndependentGenreToggles() {
        for (entry in listOf(text(R.string.create_room), text(R.string.choose_solo))) {
            compose.onNodeWithText(entry).performScrollTo().performClick()
            val any = compose.onNodeWithText(text(R.string.genre_any))
            val comedy = compose.onNodeWithText(text(R.string.genre_comedy))
            val sciFi = compose.onNodeWithText(text(R.string.genre_scifi))
            any.assertIsSelected()
            comedy.performClick()
            sciFi.performClick()
            any.assertIsNotSelected()
            comedy.assertIsSelected()
            sciFi.assertIsSelected()
            compose.onNodeWithText(text(R.string.time_limit, text(R.string.duration_hours, 2))).performScrollTo().performClick()
            comedy.performScrollTo().performClick()
            comedy.assertIsNotSelected()
            sciFi.assertIsSelected()
            any.performClick()
            sciFi.assertIsNotSelected()
            any.assertIsSelected()
            compose.onNodeWithText(text(R.string.time_limit, text(R.string.duration_hours, 2))).assertIsSelected()
            compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        }
    }
}
