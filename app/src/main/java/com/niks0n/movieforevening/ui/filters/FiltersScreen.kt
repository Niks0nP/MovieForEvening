package com.niks0n.movieforevening.ui.filters

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.ui.ScreenPreview
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.pressScale
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.theme.DarkColors
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.isLight

private val FiltersNight = DarkColors.copy(
    background = Color(0xFF150F1D),
    surfaceContainer = Color(0xFF32283B),
    onSurfaceVariant = Color(0xFFD8C9E9),
)

internal val filterColors: ColorScheme
    @Composable get() = if (appColors.isLight) appColors else FiltersNight

internal fun Modifier.filtersBackdrop(colors: ColorScheme) = drawWithCache {
    val glow = Brush.radialGradient(
        colors = if (colors.isLight) listOf(Color(0xFFEDE4FF), colors.background)
        else listOf(Color(0xFF452344), FiltersNight.background),
        center = Offset(size.width * .55f, size.height * .18f),
        radius = size.minDimension * .68f,
    )
    onDrawBehind { drawRect(glow) }
}

@Composable
internal fun FiltersScreen(
    selection: Selection,
    solo: Boolean,
    online: Boolean,
    onSelectionChange: (Selection) -> Unit,
    onMoods: () -> Unit,
    onMoreFilters: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MaterialTheme(colorScheme = filterColors) {
        SelectionLayout(
            title = stringResource(if (solo) R.string.solo else R.string.new_room),
            selection = selection,
            solo = solo,
            online = online,
            onSettings = onSettings,
            onBack = onBack,
            onStart = onStart,
            modifier = modifier,
            arrangement = Arrangement.SpaceBetween,
            pillButton = solo,
        ) {
            Column {
                if (!solo) {
                    Row(
                        modifier = Modifier.padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Wifi, null, Modifier.size(20.dp), tint = appColors.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.same_wifi), style = caption, color = appColors.onSurfaceVariant)
                    }
                }
                MoodButton(onMoods)
            }
            GenreOptions(selection, onSelectionChange)
            DurationOptions(selection, onSelectionChange)
            MoreFiltersRow(selection.filters, onMoreFilters)
        }
    }
}

@Composable
private fun MoodButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val light = appColors.isLight
    val background = if (light) Color(0xFFE1D6FB) else Color(0xFF533458)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    ) {
        val narrow = maxWidth < 336.dp
        val label = stringResource(R.string.pick_by_mood)
        val labelStyle = if (narrow) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium
        // Keep the longest word intact even when Android scales the user's fonts nonlinearly.
        val words = rememberTextMeasurer().measure(label.replace(' ', '\n'), labelStyle)
        val labelWidth = with(LocalDensity.current) { words.size.width.toDp() }
        val spaceForWolf = maxWidth - labelWidth - 48.dp
        val stacked = spaceForWolf < 108.dp
        val wolfWidth = if (stacked) minOf(maxWidth * .5f, 160.dp)
            else minOf(maxWidth * .55f, 228.dp, spaceForWolf)
        val wolfHeight = wolfWidth * 2 / 3
        val overhang = wolfHeight * .25f
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = overhang)
                .background(background, RoundedCornerShape(22.dp))
                .heightIn(min = wolfHeight - overhang + 6.dp)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(vertical = if (narrow) 6.dp else 10.dp)) {
                val stars = if (narrow) 24.dp else 26.dp
                Icon(AppIcons.Sparkles, null, Modifier.size(stars))
                Spacer(Modifier.height(if (stacked) wolfHeight - overhang - stars else 3.dp))
                Text(text = label, style = labelStyle)
            }
            if (!stacked) Spacer(Modifier.width(wolfWidth))
            Icon(AppIcons.ChevronRight, null, Modifier.size(24.dp))
        }
        Image(
            painter = painterResource(R.drawable.wolf_mood),
            contentDescription = null,
            modifier = Modifier
                .align(if (stacked) Alignment.TopEnd else Alignment.BottomEnd)
                .padding(end = 26.dp, bottom = 5.dp)
                .size(wolfWidth, wolfHeight)
                .drawWithCache {
                    val feet = Offset(size.width * .5f, size.height * .95f)
                    val shadow = Brush.radialGradient(
                        listOf(Color.Black.copy(if (light) .28f else .65f), Color.Transparent),
                        center = feet,
                        radius = size.width * .5f,
                    )
                    onDrawBehind {
                        scale(1f, .12f, pivot = feet) { drawCircle(shadow, size.width * .5f, feet) }
                    }
                },
        )
    }
}

@Preview(locale = "ru", widthDp = 390, heightDp = 770, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(locale = "ru", widthDp = 360, heightDp = 720)
@Composable
private fun FiltersScreenPreview() {
    ScreenPreview(Page.FILTERS) { frame ->
        FiltersScreen(
            selection = Selection(
                genres = setOf(stringResource(R.string.api_genre_comedy), stringResource(R.string.api_genre_mystery)),
                maxMinutes = 120,
                filters = MovieFilters(minImdb = 7.0),
            ),
            solo = true,
            online = true,
            onSelectionChange = {},
            onMoods = {},
            onMoreFilters = {},
            onSettings = {},
            onBack = {},
            onStart = {},
            modifier = frame,
        )
    }
}
