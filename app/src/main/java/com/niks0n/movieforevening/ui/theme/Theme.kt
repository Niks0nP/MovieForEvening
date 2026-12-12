package com.niks0n.movieforevening.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val colors = darkColorScheme(
    primary = Lime, onPrimary = Ink, secondary = Lilac, onSecondary = Ink, background = Ink,
    surface = Tile, onSurface = Paper, onBackground = Paper, error = Coral,
    onSurfaceVariant = Muted, outline = Muted, surfaceContainer = Tile, surfaceContainerHigh = Raised,
    secondaryContainer = Lilac, onSecondaryContainer = Ink, outlineVariant = Raised
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MovieForEveningTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = GlyanemType, shapes = shapes, content = content)
}
