package com.niks0n.movieforevening.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R

// One bundled variable family for every screen, including offline use.
@OptIn(ExperimentalTextApi::class)
private fun nunito(weight: Int, italic: Boolean = false) = Font(
    resId = if (italic) R.font.nunito_italic else R.font.nunito,
    weight = FontWeight(weight),
    style = if (italic) FontStyle.Italic else FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

val GlyanemFont = FontFamily(
    nunito(400), nunito(500), nunito(600), nunito(700), nunito(800),
    nunito(900), nunito(1000), nunito(1000, italic = true)
)

// Keep the same spacing adjustment for theme styles and custom lettering.
internal fun appLetterSpacing(baseSp: Float) = (baseSp + .5f).sp

private fun type(size: Int, height: Int, weight: Int, tracking: Float = 0f) = TextStyle(
    fontFamily = GlyanemFont, fontWeight = FontWeight(weight),
    fontSize = size.sp, lineHeight = height.sp, letterSpacing = appLetterSpacing(tracking)
)

val headline = type(34, 37, 1000, -1.15f)
val subheading = type(22, 26, 900, -.55f)
val control = type(17, 22, 800, -.25f)
val caption = type(14, 19, 600, -.1f)
val GlyanemType = Typography(
    displayLarge = type(54, 57, 1000, -2f),
    displayMedium = type(46, 49, 1000, -1.8f),
    displaySmall = type(38, 41, 1000, -1.3f),
    headlineLarge = headline,
    headlineMedium = type(30, 34, 1000, -1f),
    headlineSmall = type(26, 30, 900, -.7f),
    titleLarge = subheading,
    titleMedium = type(18, 23, 800, -.3f),
    titleSmall = type(16, 21, 800, -.2f),
    bodyLarge = type(17, 24, 600, -.15f),
    bodyMedium = type(16, 22, 600, -.1f),
    bodySmall = caption,
    labelLarge = control,
    labelMedium = type(14, 18, 800, -.1f),
    labelSmall = type(12, 16, 800)
)
