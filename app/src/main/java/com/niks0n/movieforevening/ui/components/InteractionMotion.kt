package com.niks0n.movieforevening.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

internal val Settle = CubicBezierEasing(.2f, .8f, .2f, 1f)

@Composable
internal fun Modifier.pressScale(source: MutableInteractionSource, down: Float = .967f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (pressed) down else 1f,
        spring(dampingRatio = if (pressed) 1f else .62f, stiffness = 840f),
        label = "Press",
    )
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}
