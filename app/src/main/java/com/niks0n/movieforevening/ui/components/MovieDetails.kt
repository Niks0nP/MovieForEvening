package com.niks0n.movieforevening.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.SeriesInfo
import com.niks0n.movieforevening.ui.PreviewTheme
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.displayName
import com.niks0n.movieforevening.ui.text.facts
import com.niks0n.movieforevening.ui.text.genreNames
import com.niks0n.movieforevening.ui.text.label
import com.niks0n.movieforevening.ui.text.scores
import com.niks0n.movieforevening.ui.text.statusText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline
import java.text.NumberFormat

@Composable
internal fun MovieDetailsContent(movie: Movie, close: () -> Unit) {
    val text = LocalMovieText.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(text.title(movie), style = headline)
        Text(
            text = listOfNotNull(
                stringResource(movie.kind.label),
                movie.facts(withRating = false),
                movie.ageRating?.let { stringResource(R.string.age_value, it) },
            )
                .joinToString(stringResource(R.string.meta_separator)),
            style = control.copy(fontSize = 16.sp),
            color = appColors.primary,
        )
        movie.series?.let { SeriesFacts(it) }
        val regions = movie.productionRegions.orEmpty().map { it.displayName() }
        if (regions.isNotEmpty()) {
            Text(
                text = regions.joinToString(stringResource(R.string.meta_separator)),
                style = caption,
                color = appColors.onSurfaceVariant,
            )
        }
        val scores = movie.scores()
        if (scores.isNotEmpty()) Text(scores, style = control)
        movie.grossUsd?.let { amount ->
            val value = remember(text.locale, amount) { NumberFormat.getIntegerInstance(text.locale).format(amount) }

            Text(
                text = stringResource(R.string.worldwide_gross, value),
                style = caption,
                color = appColors.onSurfaceVariant,
            )
        }
        Text(
            text = movie.genreNames(),
            style = control.copy(fontSize = 16.sp),
            color = appColors.secondary,
        )
        val description = text.description(movie)

        Text(
            text = description.ifBlank { stringResource(R.string.missing_description) },
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 24.sp,
        )
        if (movie.id.startsWith("sample:")) {
            Text(
                text = stringResource(R.string.estimated_figures),
                style = caption,
                color = appColors.onSurfaceVariant,
            )
        }
        Action(
            text = stringResource(R.string.got_it),
            click = close,
        )
    }
}

@Composable
internal fun SeriesFacts(info: SeriesInfo) {
    val status = listOfNotNull(
        if (info.miniSeries) stringResource(R.string.mini_series) else null,
        info.statusText(),
    ).joinToString(stringResource(R.string.meta_separator))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = status,
            style = control,
            color = appColors.secondary,
        )
        Text(
            text = listOf(
                pluralStringResource(R.plurals.season_count, info.seasons, info.seasons),
                pluralStringResource(R.plurals.episode_count, info.episodes, info.episodes),
            ).joinToString(stringResource(R.string.meta_separator)),
            style = control,
        )
    }
}

@Preview(locale = "ru")
@Composable
private fun MovieDetailsPreview() {
    PreviewTheme {
        MovieDetailsContent(LocalMovieText.current.samples.movies.first(), close = {})
    }
}
