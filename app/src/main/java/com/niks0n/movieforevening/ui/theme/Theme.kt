package com.niks0n.movieforevening.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import com.niks0n.movieforevening.LocalMovieText
import com.niks0n.movieforevening.MovieText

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
    val resources = LocalResources.current
    val movieText = remember(LocalConfiguration.current) { MovieText(resources) }
    CompositionLocalProvider(LocalMovieText provides movieText) {
        MaterialTheme(colorScheme = colors, typography = GlyanemType, shapes = shapes, content = content)
    }
}
