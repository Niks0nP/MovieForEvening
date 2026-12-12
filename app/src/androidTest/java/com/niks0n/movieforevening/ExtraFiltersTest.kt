package com.niks0n.movieforevening

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
        compose.onNodeWithContentDescription("Минимальный рейтинг $name").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(score) }
    }

    @Test fun allSixFiltersAndDetailsAgree() {
        click("Выбрать для себя")
        click("Ещё фильтры")
        click("Мультфильм")
        rating("Кинопоиск", 7.5f)
        rating("IMDb", 7.0f)
        compose.onNodeWithText("С").performScrollTo().performTextReplacement("2024")
        compose.onNodeWithText("По").performScrollTo().performTextReplacement("2023")
        compose.onNodeWithText("Применить").assertIsNotEnabled()
        compose.onNodeWithText("По").performTextReplacement("2024")
        compose.onNodeWithText("По").performImeAction()
        click("12+")
        click("1 млрд")
        compose.onNodeWithText("В демо найдено 1 из 20").assertIsDisplayed()
        click("Применить")
        click("Начать подбор")
        compose.waitUntil(5000) { compose.onAllNodesWithText("1 / 1").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Головоломка 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("О фильме").performClick()
        compose.onNodeWithText("Сборы в мире", substring = true).assertIsDisplayed()
    }

    @Test fun roomBackCancelsChangesAndResetKeepsGenre() {
        click("Создать комнату")
        click("Детектив")
        click("Ещё фильтры")
        click("Сериал")
        compose.onNodeWithContentDescription("Назад").performClick()
        click("Ещё фильтры")
        compose.onNodeWithText("Фильм").assertIsSelected()
        click("Сериал")
        click("Применить")
        compose.onNodeWithText("Для сериалов учитываем одну серию").performScrollTo().assertIsDisplayed()
        click("Ещё фильтры")
        compose.onNodeWithText("Сериал").assertIsSelected()
        click("Сбросить")
        click("Применить")
        compose.onNodeWithText("Детектив").assertIsSelected()
        compose.onNodeWithText("Фильм · КП от 6,5").assertIsDisplayed()
    }
}
