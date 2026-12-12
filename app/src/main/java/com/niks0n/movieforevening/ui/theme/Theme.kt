package com.niks0n.movieforevening.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val colors = darkColorScheme(
    primary = Lime, onPrimary = Ink, secondary = Lilac, background = Ink,
    surface = Tile, onSurface = Paper, onBackground = Paper, error = Coral,
    onSurfaceVariant = Muted, outline = Muted, surfaceContainer = Tile
)

@Composable
fun MovieForEveningTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
