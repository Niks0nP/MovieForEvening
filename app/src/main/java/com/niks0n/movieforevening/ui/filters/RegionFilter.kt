package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.ProductionRegion
import com.niks0n.movieforevening.ui.text.displayName

@Composable
internal fun RegionOptions(draft: MovieFilters, onChange: (MovieFilters) -> Unit) {
    SectionTitle(stringResource(R.string.production_country), stringResource(R.string.region_hint))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Choice(stringResource(R.string.region_any), draft.regions.isEmpty(), horizontalPadding = 10.dp) {
            onChange(draft.toggleRegion(null))
        }
        ProductionRegion.entries.forEach { region ->
            Choice(region.displayName(), region in draft.regions, horizontalPadding = 10.dp) {
                onChange(draft.toggleRegion(region))
            }
        }
    }
}
