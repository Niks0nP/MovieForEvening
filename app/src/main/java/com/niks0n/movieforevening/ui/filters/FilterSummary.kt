package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.displayName
import com.niks0n.movieforevening.ui.text.label
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
internal fun Long.grossThreshold() = if (this == 1_000_000_000L) stringResource(R.string.gross_billion)
    else stringResource(R.string.gross_millions, this / 1_000_000)

@Composable
internal fun MovieFilters.contentSummary(): String {
    val entries = mutableListOf(stringResource(contentType?.label ?: R.string.type_any))
    if (completedOnly) entries += stringResource(R.string.completed_only)
    if (miniSeriesOnly) entries += stringResource(R.string.mini_series_only)
    return entries.joinToString(stringResource(R.string.meta_separator))
}

@Composable
internal fun MovieFilters.regionSummary() = regions.map { it.displayName() }
    .joinToString(stringResource(R.string.meta_separator))

@Composable
internal fun MovieFilters.ratingSummary(): String {
    val text = LocalMovieText.current
    return listOfNotNull(
        minKp?.let { stringResource(R.string.summary_kp, text.threshold(it)) },
        minImdb?.let { stringResource(R.string.summary_imdb, text.threshold(it)) },
    ).joinToString(stringResource(R.string.meta_separator))
}

@Composable
internal fun MovieFilters.yearSummary() = when {
    yearFrom != null && yearFrom == yearTo -> yearFrom.toString()
    yearFrom != null && yearTo != null -> stringResource(R.string.summary_years, yearFrom, yearTo)
    yearFrom != null -> stringResource(R.string.summary_from_year, yearFrom)
    yearTo != null -> stringResource(R.string.summary_to_year, yearTo)
    else -> null
}

@Composable
internal fun MovieFilters.ageSummary() = maxAge?.let { stringResource(R.string.summary_age, it) }

@Composable
internal fun MovieFilters.grossSummary() = minGrossUsd?.let {
    stringResource(R.string.summary_gross, it.grossThreshold().replace(' ', '\u202f'))
}

@Composable
private fun MovieFilters.summary() = listOfNotNull(
    contentSummary(), regionSummary(), ratingSummary(), yearSummary(), ageSummary(), grossSummary(),
).filter { it.isNotEmpty() }.joinToString(stringResource(R.string.meta_separator))

@Composable
internal fun MoreFiltersRow(filters: MovieFilters, edit: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(appColors.surfaceContainer)
            .clickable(role = Role.Button, onClick = edit)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.Filters,
            modifier = Modifier.size(32.dp),
            contentDescription = null,
            tint = appColors.secondary,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.more_filters),
                style = MaterialTheme.typography.titleMedium,
                color = appColors.onSurface,
            )
            Text(
                text = filters.summary(),
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = appColors.onSurface,
            modifier = Modifier.size(24.dp),
        )
    }
}
