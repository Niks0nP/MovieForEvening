package com.niks0n.movieforevening.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.ProductionRegion

@Composable
internal fun ProductionRegion.displayName() = stringResource(
    when (this) {
        ProductionRegion.RUSSIA -> R.string.region_russia
        ProductionRegion.EUROPE -> R.string.region_europe
        ProductionRegion.ASIA -> R.string.region_asia
        ProductionRegion.NORTH_AMERICA -> R.string.region_north_america
        ProductionRegion.SOUTH_AMERICA -> R.string.region_south_america
    }
)
