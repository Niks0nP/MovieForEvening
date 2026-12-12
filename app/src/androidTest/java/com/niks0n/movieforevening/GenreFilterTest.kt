package com.niks0n.movieforevening

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class GenreFilterTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun roomAndSoloAllowIndependentGenreToggles() {
        for (entry in listOf("Создать комнату", "Выбрать для себя")) {
            compose.onNodeWithText(entry).performScrollTo().performClick()
            val any = compose.onNodeWithText("Любой")
            val comedy = compose.onNodeWithText("Комедия")
            val sciFi = compose.onNodeWithText("Фантастика")
            any.assertIsSelected()
            comedy.performClick()
            sciFi.performClick()
            any.assertIsNotSelected()
            comedy.assertIsSelected()
            sciFi.assertIsSelected()
            compose.onNodeWithText("До 2 ч").performScrollTo().performClick()
            comedy.performScrollTo().performClick()
            comedy.assertIsNotSelected()
            sciFi.assertIsSelected()
            any.performClick()
            sciFi.assertIsNotSelected()
            any.assertIsSelected()
            compose.onNodeWithText("До 2 ч").assertIsSelected()
            compose.onNodeWithContentDescription("Назад").performScrollTo().performClick()
        }
    }
}
