package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.ui.text.label
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption

private val grossOptions = listOf(10L, 50L, 100L, 500L, 1000L).map { it * 1_000_000 }

@Composable
internal fun ContentTypeOptions(
    draft: MovieFilters,
    online: Boolean,
    onChange: (MovieFilters) -> Unit
) {
    SectionTitle(stringResource(R.string.content_type))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Choice(
            stringResource(R.string.type_any),
            draft.contentType == null,
            horizontalPadding = 9.dp
        ) {
            onChange(draft.selectType(null))
        }
        ContentType.entries.forEach { type ->
            Choice(
                stringResource(type.label),
                draft.contentType == type,
                horizontalPadding = 9.dp
            ) {
                onChange(draft.selectType(type))
            }
        }
    }
    if (online && draft.includesEpisodes) {
        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Choice(stringResource(R.string.completed_only), draft.completedOnly) {
                onChange(draft.copy(completedOnly = !draft.completedOnly, minGrossUsd = null))
            }
            Choice(stringResource(R.string.mini_series_only), draft.miniSeriesOnly) {
                onChange(draft.copy(miniSeriesOnly = !draft.miniSeriesOnly, minGrossUsd = null))
            }
        }
    }
}

@Composable
internal fun AgeOptions(draft: MovieFilters, onChange: (MovieFilters) -> Unit) {
    SectionTitle(stringResource(R.string.age_limit), stringResource(R.string.age_limit_hint))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Choice(
            stringResource(R.string.age_any),
            draft.maxAge == null
        ) { onChange(draft.copy(maxAge = null)) }
        listOf(0, 6, 12, 16, 18).forEach { age ->
            Choice(
                stringResource(R.string.age_value, age),
                draft.maxAge == age
            ) { onChange(draft.copy(maxAge = age)) }
        }
    }
}

@Composable
internal fun GrossOptions(draft: MovieFilters, onChange: (MovieFilters) -> Unit) {
    SectionTitle(stringResource(R.string.box_office), stringResource(R.string.box_office_hint))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Choice(
            stringResource(R.string.box_office_any),
            draft.minGrossUsd == null
        ) { onChange(draft.copy(minGrossUsd = null)) }
        grossOptions.forEach { amount ->
            Choice(amount.grossThreshold(), draft.minGrossUsd == amount) {
                onChange(draft.copy(minGrossUsd = amount))
            }
        }
    }
    if (draft.minGrossUsd != null) {
        Text(
            stringResource(R.string.missing_gross_hint),
            Modifier.padding(top = 6.dp), color = appColors.onSurfaceVariant, style = caption
        )
    }
}
