package com.niks0n.movieforevening.ui.result

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.theme.GlyanemFont
import com.niks0n.movieforevening.ui.theme.Ink
import com.niks0n.movieforevening.ui.theme.Lilac
import com.niks0n.movieforevening.ui.theme.Lime
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.appLetterSpacing
import com.niks0n.movieforevening.ui.theme.isLight

@Composable
internal fun MatchTitle(time: State<Float>, compact: Boolean) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val em = minOf(maxWidth * .223f, if (compact) 62.dp else 88.dp)
        val type = with(density) { em.toSp() }
        val light = appColors.isLight
        val gradient = if (light) listOf(Color(0xFF8757D4), appColors.secondary, Color(0xFF422473))
            else listOf(Color(0xFFF9FFDA), Lime, Color(0xFFADEA50))
        Text(
            text = stringResource(R.string.match_title),
            modifier = Modifier
                .semantics { heading() }
                .graphicsLayer {
                    val p = Pop.transform(time.value.phase(0, 410))
                    alpha = time.value.phase(0, 115)
                    scaleX = .57f + .43f * p
                    scaleY = scaleX
                    rotationZ = -4f - (1 - p) * 6f
                    translationY = 14.dp.toPx() * (1 - p)
                },
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = GlyanemFont,
                fontWeight = FontWeight(1000),
                fontStyle = FontStyle.Italic,
                fontSize = type,
                lineHeight = type * 1.08f,
                letterSpacing = appLetterSpacing(type.value * -.055f),
                brush = Brush.verticalGradient(gradient),
                shadow = Shadow(if (light) Lilac else Color(0xFF8559D9), Offset(0f, with(density) { 3.dp.toPx() }), 1f),
            ),
        )
    }
}

@Composable
internal fun PairedHearts(time: State<Float>) {
    Box(
        modifier = Modifier.offset(y = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        for (side in listOf(-1, 1)) {
            val color = if (side < 0) Lilac else Lime
            val shape = RoundedCornerShape(13.dp)

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .graphicsLayer {
                        val p = Pop.transform(time.value.phase(265, 735))
                        alpha = time.value.phase(265, 410)
                        scaleX = .35f + .65f * p
                        scaleY = scaleX
                        rotationZ = side * (13f + 32f * (1f - p))
                        translationX = side * (17.dp.toPx() + 94.dp.toPx() * (1f - p))
                        translationY = -34.dp.toPx() * (1f - p)
                    }
                    .background(color, shape)
                    .border(2.dp, Ink, shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(23.dp),
                    tint = Ink,
                )
            }
        }
    }
}
