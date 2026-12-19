package com.niks0n.movieforevening.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.limeTint

@Composable
internal fun Modifier.selectionSurface(selected: Boolean): Modifier {
    val shape = RoundedCornerShape(20.dp)
    val fill by animateColorAsState(
        if (selected) appColors.limeTint else appColors.surfaceContainer,
        tween(180),
        label = "Selection fill",
    )
    return clip(shape)
        .background(fill)
        .border(1.5.dp, selectionAccent(selected), shape)
}

@Composable
private fun selectionAccent(selected: Boolean): Color = animateColorAsState(
    if (selected) appColors.primary else Color.Transparent,
    tween(180),
    label = "Selection accent",
).value

@Composable
internal fun SelectionIndicator(selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(22.dp)
            .background(selectionAccent(selected), CircleShape)
            .border(
                1.5.dp,
                if (selected) appColors.primary else appColors.onSurfaceVariant.copy(.5f),
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = appColors.onPrimary,
            )
        }
    }
}
