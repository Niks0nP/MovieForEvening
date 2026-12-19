package com.niks0n.movieforevening.ui.catalog

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.ThemeMode
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.theme.DarkColors
import com.niks0n.movieforevening.ui.theme.LightColors
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
internal fun ThemePicker(current: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ThemeMode.entries.forEach { mode ->
            val selected = mode == current
            val shape = RoundedCornerShape(18.dp)
            val label = when (mode) {
                ThemeMode.SYSTEM -> R.string.theme_system
                ThemeMode.LIGHT -> R.string.theme_light
                ThemeMode.DARK -> R.string.theme_dark
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .selectable(selected, role = Role.RadioButton) { onSelect(mode) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) appColors.secondary else appColors.outlineVariant,
                            shape,
                        ),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp),
                    ) {
                        when (mode) {
                            ThemeMode.LIGHT -> preview(LightColors)
                            ThemeMode.DARK -> preview(DarkColors)
                            ThemeMode.SYSTEM -> {
                                preview(LightColors)
                                clipRect(left = center.x) { preview(DarkColors) }
                            }
                        }
                    }
                    if (selected) {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = null,
                            tint = appColors.onSecondary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp)
                                .size(20.dp)
                                .background(appColors.secondary, CircleShape)
                                .padding(3.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(label),
                    modifier = Modifier.padding(vertical = 8.dp),
                    textAlign = TextAlign.Center,
                    color = if (selected) appColors.secondary else appColors.onSurface,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

private fun DrawScope.preview(colors: ColorScheme) {
    drawRect(colors.background)
    val x = size.width * .14f
    val radius = CornerRadius(8.dp.toPx())
    drawCircle(colors.secondaryContainer, 7.dp.toPx(), Offset(x + 7.dp.toPx(), 19.dp.toPx()))
    drawRoundRect(
        colors.onSurface,
        Offset(x, 34.dp.toPx()),
        Size(size.width * .44f, 5.dp.toPx()),
        radius,
    )
    drawRoundRect(
        colors.primaryContainer,
        Offset(x, 48.dp.toPx()),
        Size(size.width * .72f, 15.dp.toPx()),
        radius,
    )
}
