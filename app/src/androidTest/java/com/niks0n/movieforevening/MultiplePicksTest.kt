package com.niks0n.movieforevening

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class MultiplePicksTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun click(label: String) {
        val button = compose.onNodeWithText(label)
        if (!button.isDisplayed()) button.performScrollTo()
        button.performClick()
    }
    private fun vote(yes: Boolean) {
        compose.onNodeWithContentDescription(if (yes) "Нравится" else "Пропустить").performClick()
        compose.waitForIdle()
    }

    @Test fun homeShortcutsOpenCatalogAndHistory() {
        compose.onNodeWithContentDescription("Настройки каталога").performClick()
        compose.onNodeWithText("Каталог").assertIsDisplayed()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithContentDescription("Сохранённые").performClick()
        compose.onNodeWithText("Сохранённые").assertIsDisplayed()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithText("Создать комнату").assertIsDisplayed()
    }

    @Test fun continueAndReloadKeepPicksUntilEnd() {
        click("Выбрать для себя")
        click("Начать подбор")
        compose.waitUntil(5000) { compose.onAllNodesWithText("1 / 5").fetchSemanticsNodes().isNotEmpty() }
        vote(true)
        click("Продолжить выбор")
        compose.onNodeWithText("2 / 5").assertIsDisplayed()
        repeat(3) { vote(false) }
        vote(true)
        click("К итогам")
        compose.onNodeWithText("2").assertIsDisplayed()
        click("Загрузить новые фильмы")
        compose.onNodeWithText("1 / 5").assertIsDisplayed()
        vote(true)
        click("Продолжить выбор")
        repeat(4) { vote(false) }
        compose.onNodeWithText("3").assertIsDisplayed()
        click("Загрузить новые фильмы")
        repeat(5) { vote(false) }
        compose.onNodeWithText("Загрузить новые фильмы").assertDoesNotExist()
        compose.onNodeWithText("Карточек за вечер · 15").assertIsDisplayed()
        compose.onNodeWithText("3").assertIsDisplayed()
        click("Закончить выбор")
        compose.onNodeWithText("Создать комнату").assertExists()
    }
}
