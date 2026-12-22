package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.durationText
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
private fun OptionGroup(
    title: String,
    hint: String?,
    content: @Composable () -> Unit,
) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = filterHeading,
        )
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.onSurfaceVariant,
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            maxItemsInEachRow = 3,
        ) {
            content()
        }
    }
}

@Composable
internal fun GenreOptions(
    selection: Selection,
    onChange: (Selection) -> Unit,
) {
    val genreKeys = listOf(
        R.string.api_genre_comedy, R.string.api_genre_scifi, R.string.api_genre_drama,
        R.string.api_genre_romance, R.string.api_genre_mystery, R.string.api_genre_adventure,
        R.string.api_genre_thriller,
    )
    OptionGroup(stringResource(R.string.genres), stringResource(R.string.genre_hint)) {
        Choice(
            label = stringResource(R.string.genre_any),
            selected = selection.genres.isEmpty(),
        ) { onChange(selection.toggleGenre(null)) }
        genreKeys.forEach { key ->
            val genre = stringResource(key)
            Choice(
                label = LocalMovieText.current.genre(genre),
                selected = genre in selection.genres,
            ) { onChange(selection.toggleGenre(genre)) }
        }
    }
}

@Composable
internal fun DurationOptions(
    selection: Selection,
    onChange: (Selection) -> Unit,
) {
    val times = buildList {
        if (selection.filters.contentType != ContentType.MOVIE || selection.maxMinutes < 100) {
            add(30)
            add(60)
        }
        addAll(listOf(100, 120, 150, 240, Selection.ANY_DURATION))
    }
    val hint = if (selection.filters.includesEpisodes) stringResource(R.string.series_time_hint) else null
    OptionGroup(stringResource(R.string.duration), hint) {
        times.forEach { minutes ->
            val label = if (minutes == Selection.ANY_DURATION) stringResource(R.string.time_any)
                else stringResource(R.string.time_limit, durationText(minutes))
            Choice(
                label = label,
                selected = selection.maxMinutes == minutes,
            ) {
                onChange(selection.copy(maxMinutes = minutes))
            }
        }
    }
}
