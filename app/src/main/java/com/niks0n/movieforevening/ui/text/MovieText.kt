package com.niks0n.movieforevening.ui.text

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Movie
import java.text.NumberFormat
import java.util.Locale

internal val LocalMovieText = staticCompositionLocalOf<MovieText> { error("ProvideMovieText is missing") }

internal class MovieText(resources: Resources) {
    val samples = SampleCatalog(resources::getString)
    val locale: Locale = resources.configuration.locales[0]
    private val english = locale.language == Locale.ENGLISH.language

    // Stable genre keys are shared by the offline catalog, the API response and saved cards.
    private val genres by lazy { genreNames(resources) }
    private fun genreNames(resources: Resources) = mapOf(
        resources.getString(R.string.api_genre_comedy).lowercase() to resources.getString(R.string.genre_comedy),
        resources.getString(R.string.api_genre_scifi).lowercase() to resources.getString(R.string.genre_scifi),
        resources.getString(R.string.api_genre_drama).lowercase() to resources.getString(R.string.genre_drama),
        resources.getString(R.string.api_genre_romance).lowercase() to resources.getString(R.string.genre_romance),
        resources.getString(R.string.api_genre_mystery).lowercase() to resources.getString(R.string.genre_mystery),
        resources.getString(R.string.api_genre_adventure).lowercase() to resources.getString(R.string.genre_adventure),
        resources.getString(R.string.api_genre_thriller).lowercase() to resources.getString(R.string.genre_thriller),
        resources.getString(R.string.api_genre_musical).lowercase() to resources.getString(R.string.genre_musical),
        resources.getString(R.string.api_genre_fantasy).lowercase() to resources.getString(R.string.genre_fantasy),
        resources.getString(R.string.api_genre_action).lowercase() to resources.getString(R.string.genre_action),
        resources.getString(R.string.api_genre_horror).lowercase() to resources.getString(R.string.genre_horror),
        resources.getString(R.string.api_genre_crime).lowercase() to resources.getString(R.string.genre_crime),
        resources.getString(R.string.api_genre_biography).lowercase() to resources.getString(R.string.genre_biography),
        resources.getString(R.string.api_genre_cartoon).lowercase() to resources.getString(R.string.genre_cartoon),
        resources.getString(R.string.api_genre_anime).lowercase() to resources.getString(R.string.genre_anime),
        resources.getString(R.string.api_genre_western).lowercase() to resources.getString(R.string.genre_western),
        resources.getString(R.string.api_genre_war).lowercase() to resources.getString(R.string.genre_war),
        resources.getString(R.string.api_genre_sports).lowercase() to resources.getString(R.string.genre_sports),
        resources.getString(R.string.api_genre_history).lowercase() to resources.getString(R.string.genre_history),
        resources.getString(R.string.api_genre_family).lowercase() to resources.getString(R.string.genre_family),
        resources.getString(R.string.api_genre_documentary).lowercase() to resources.getString(R.string.genre_documentary),
        resources.getString(R.string.api_genre_children).lowercase() to resources.getString(R.string.genre_children),
        resources.getString(R.string.api_genre_short).lowercase() to resources.getString(R.string.genre_short),
        resources.getString(R.string.api_genre_music).lowercase() to resources.getString(R.string.genre_music),
        resources.getString(R.string.api_genre_film_noir).lowercase() to resources.getString(R.string.genre_film_noir),
        resources.getString(R.string.api_genre_news).lowercase() to resources.getString(R.string.genre_news),
        resources.getString(R.string.api_genre_concert).lowercase() to resources.getString(R.string.genre_concert),
        resources.getString(R.string.api_genre_game).lowercase() to resources.getString(R.string.genre_game),
        resources.getString(R.string.api_genre_talk).lowercase() to resources.getString(R.string.genre_talk),
        resources.getString(R.string.api_genre_reality).lowercase() to resources.getString(R.string.genre_reality),
        resources.getString(R.string.api_genre_soap).lowercase() to resources.getString(R.string.genre_soap),
        resources.getString(R.string.api_genre_ceremony).lowercase() to resources.getString(R.string.genre_ceremony),
        resources.getString(R.string.api_genre_adult).lowercase() to resources.getString(R.string.genre_adult),
    )

    fun threshold(rating: Double): String = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
    }.format(rating)

    fun genre(value: String): String = genres[value.lowercase()] ?: value

    fun title(movie: Movie): String =
        if (english && !movie.englishTitle.isNullOrBlank()) movie.englishTitle
        else samples.localized(movie).title

    fun description(movie: Movie): String = samples.localized(movie).description
}

@Composable
internal fun ProvideMovieText(content: @Composable () -> Unit) {
    val resources = LocalResources.current
    val movieText = remember(LocalConfiguration.current) { MovieText(resources) }
    CompositionLocalProvider(LocalMovieText provides movieText, content = content)
}

internal val ContentType.label: Int
    get() = when (this) {
        ContentType.MOVIE -> R.string.type_movie
        ContentType.SERIES -> R.string.type_series
        ContentType.CARTOON -> R.string.type_cartoon
        ContentType.ANIMATED_SERIES -> R.string.type_animated_series
        ContentType.ANIME -> R.string.type_anime
        ContentType.ANIME_SERIES -> R.string.type_anime_series
    }

@Composable
internal fun durationText(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.duration_minutes, minutes)
    minutes % 60 == 0 -> stringResource(R.string.duration_hours, minutes / 60)
    else -> stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60)
}
