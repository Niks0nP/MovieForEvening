package com.niks0n.movieforevening.ui.filters

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.subheading

internal val filterControl = control.copy(fontWeight = FontWeight.Bold)
internal val filterHeading = subheading.copy(fontWeight = FontWeight.Bold)
private val choiceLabel = filterControl.copy(fontSize = 15.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)

@Composable
internal fun Choice(
    label: String,
    selected: Boolean,
    horizontalPadding: Dp = 15.dp,
    click: () -> Unit,
) {
    val colors = appColors
    // Both colors read the same progress during drawing, without recomposing the chip each frame.
    val progress by animateFloatAsState(if (selected) 1f else 0f, tween(180), label = "Filter selection")

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .selectable(selected, onClick = click)
            .padding(vertical = 4.dp)
            .drawBehind {
                drawRoundRect(
                    lerp(colors.surfaceContainer, colors.secondaryContainer, progress),
                    cornerRadius = CornerRadius(size.minDimension / 2),
                )
            }
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            color = { lerp(colors.onSurface, colors.onSecondaryContainer, progress) },
            style = choiceLabel,
        )
    }
}

@Composable
internal fun SectionTitle(title: String, hint: String? = null) {
    Text(
        text = title,
        modifier = Modifier.semantics { heading() },
        style = filterHeading,
    )
    if (hint != null) {
        Text(
            text = hint,
            modifier = Modifier.padding(top = 3.dp),
            style = caption,
            color = appColors.onSurfaceVariant,
        )
    }
    Spacer(Modifier.height(7.dp))
}
