package com.niks0n.movieforevening.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val Ink = Color(0xFF131217)
val Tile = Color(0xFF242329)
val Raised = Color(0xFF302E37)
val Paper = Color(0xFFFFFBF4)
val Muted = Color(0xFFB7B4C0)
val Lime = Color(0xFFD4FA70)
val Lilac = Color(0xFFCAB6FF)
val Coral = Color(0xFFFF897D)

internal val DarkColors = darkColorScheme(
    primary = Lime,
    onPrimary = Ink,
    primaryContainer = Lime,
    onPrimaryContainer = Ink,
    secondary = Lilac,
    onSecondary = Ink,
    secondaryContainer = Lilac,
    onSecondaryContainer = Ink,
    error = Coral,
    onError = Ink,
    errorContainer = Coral,
    onErrorContainer = Ink,
    background = Ink,
    onBackground = Paper,
    surface = Tile,
    onSurface = Paper,
    surfaceContainer = Tile,
    surfaceContainerHigh = Raised,
    onSurfaceVariant = Muted,
    outline = Muted,
    outlineVariant = Raised,
)

// Keep the candy colours for filled controls. Text and icons need deeper shades on ivory.
private val Plum = Color(0xFF251F31)
private val Mist = Color(0xFFEFEBF5)
internal val LightColors = lightColorScheme(
    primary = Color(0xFF3D5C09),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9F264),
    onPrimaryContainer = Ink,
    secondary = Color(0xFF62419C),
    onSecondary = Color.White,
    secondaryContainer = Lilac,
    onSecondaryContainer = Ink,
    error = Color(0xFFAD333A),
    onError = Color.White,
    errorContainer = Color(0xFFFF9388),
    onErrorContainer = Ink,
    background = Paper,
    onBackground = Plum,
    surface = Color(0xFFFFFDFA),
    onSurface = Plum,
    surfaceContainer = Mist,
    surfaceContainerHigh = Mist,
    onSurfaceVariant = Color(0xFF635D70),
    outline = Color(0xFF7E758D),
    outlineVariant = Color(0xFFD8D0E5),
)

internal val ColorScheme.isLight get() = background.luminance() > .5f
internal val ColorScheme.limeTint get() = primaryContainer.copy(if (isLight) .26f else .1f)
internal val ColorScheme.lilacTint get() = secondaryContainer.copy(if (isLight) .32f else .12f)
