package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.ui.components.SectionLabel
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.durationText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption

@Composable
internal fun GenreOptions(
    selection: Selection,
    compact: Boolean,
    onChange: (Selection) -> Unit,
) {
    val genreKeys = listOf(
        R.string.api_genre_comedy, R.string.api_genre_scifi, R.string.api_genre_drama,
        R.string.api_genre_romance, R.string.api_genre_mystery, R.string.api_genre_adventure,
        R.string.api_genre_thriller,
    )
    SectionLabel(stringResource(R.string.genre_question), compact)
    Text(
        text = stringResource(if (selection.genres.size > 1) R.string.genre_match_any else R.string.genre_hint),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (compact) 4.dp else 10.dp),
        style = caption,
        color = appColors.onSurfaceVariant,
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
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
    compact: Boolean,
    onChange: (Selection) -> Unit,
) {
    val times = buildList {
        if (selection.filters.contentType != ContentType.MOVIE || selection.maxMinutes < 100) {
            add(30)
            add(60)
        }
        addAll(listOf(100, 120, 150, 240, Selection.ANY_DURATION))
    }
    SectionLabel(stringResource(R.string.time_question), compact)
    if (selection.filters.includesEpisodes) {
        Text(
            text = stringResource(R.string.series_time_hint),
            modifier = Modifier.padding(bottom = 6.dp),
            style = caption,
            color = appColors.onSurfaceVariant,
        )
    }
    times.chunked(2).forEach { pair ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (minutes in pair) {
                val label = if (minutes == Selection.ANY_DURATION) stringResource(R.string.time_any)
                    else stringResource(R.string.time_limit, durationText(minutes))
                Choice(
                    label = label,
                    selected = selection.maxMinutes == minutes,
                    modifier = Modifier.weight(1f),
                ) {
                    onChange(selection.copy(maxMinutes = minutes))
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
}
