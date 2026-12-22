package com.niks0n.movieforevening.ui.text

import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import com.niks0n.movieforevening.R
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageTest {
    @Test fun roomAndSavedCardsFollowTheReadersLanguage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fun resources(language: String) = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
        ).resources
        val en = resources("en-GB")
        val ru = resources("ru-RU")
        assertTrue(en.getQuantityString(R.plurals.demo_catalog_hint, 1, 1).contains("1 title "))
        assertTrue(en.getQuantityString(R.plurals.demo_catalog_hint, 20, 20).contains("20 titles "))
        assertTrue(ru.getQuantityString(R.plurals.demo_catalog_hint, 1, 1).contains("1 карточка"))
        assertTrue(ru.getQuantityString(R.plurals.demo_catalog_hint, 2, 2).contains("2 карточки"))
        assertTrue(ru.getQuantityString(R.plurals.demo_catalog_hint, 20, 20).contains("20 карточек"))
        val english = MovieText(en)
        val russian = MovieText(ru)
        assertEquals("Create a room", en.getString(R.string.create_room))
        assertEquals("Создать комнату", ru.getString(R.string.create_room))
        assertEquals("7.5", english.threshold(7.5))
        assertEquals("7,5", russian.threshold(7.5))
        assertEquals("7,0", russian.threshold(7.0))
        val apiGenre = en.getString(R.string.api_genre_scifi)
        assertEquals("Фантастика", apiGenre)
        assertEquals("Sci-Fi", english.genre(apiGenre))
        assertEquals("Фантастика", russian.genre(apiGenre))
        val movie = russian.samples.movies.first()
        assertEquals("Interstellar", english.title(movie))
        assertEquals("Интерстеллар", russian.title(english.samples.movies.first()))
        assertNotEquals(english.description(movie), russian.description(movie))
        val live = movie.copy(id = "kp:1", englishTitle = "Example")
        assertEquals("Example", english.title(live))
        assertEquals(live.title, russian.title(live))
        assertEquals(live.title, english.title(live.copy(englishTitle = null)))
    }
}
