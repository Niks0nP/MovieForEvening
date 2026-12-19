package com.niks0n.movieforevening.ui.filters

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.MoodChoice
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.limeTint

@Composable
internal fun MoodScreen(
    choice: MoodChoice?,
    solo: Boolean,
    online: Boolean,
    onChoose: (Mood) -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectionLayout(
        title = stringResource(R.string.mood_title),
        selection = choice?.selection,
        solo = solo,
        online = online,
        onSettings = onSettings,
        onBack = onBack,
        onStart = onStart,
        modifier = modifier,
    ) { height ->
        val spacious = height >= 750.dp
        val rowPadding = when {
            height < CompactSelectionHeight -> 3.dp
            spacious -> 11.dp
            else -> 6.dp
        }
        Text(
            text = stringResource(R.string.mood_hint),
            modifier = Modifier.padding(bottom = if (spacious) 16.dp else 6.dp),
            color = appColors.onSurfaceVariant,
            style = caption,
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(if (spacious) 8.dp else 4.dp),
        ) {
            Mood.entries.forEach { mood ->
                MoodRow(
                    mood = mood,
                    selected = choice?.mood == mood,
                    verticalPadding = rowPadding,
                ) { onChoose(mood) }
            }
        }
    }
}

@Composable
private fun MoodRow(
    mood: Mood,
    selected: Boolean,
    verticalPadding: Dp,
    onClick: () -> Unit,
) {
    val labels = mood.labels
    val shape = RoundedCornerShape(20.dp)
    val fill by animateColorAsState(
        if (selected) appColors.limeTint else appColors.surfaceContainer,
        tween(180),
        label = "Mood fill",
    )
    val accent by animateColorAsState(
        if (selected) appColors.primary else Color.Transparent,
        tween(180),
        label = "Mood border",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(1.5.dp, accent, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(labels.icon),
            fontSize = 25.sp,
            lineHeight = 32.sp,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = stringResource(labels.title),
                color = if (selected) appColors.primary else appColors.onSurface,
                style = control,
            )
            Text(
                text = stringResource(labels.hint),
                color = appColors.onSurfaceVariant,
                style = caption,
            )
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(accent, CircleShape)
                .border(
                    1.5.dp,
                    if (selected) appColors.primary else appColors.onSurfaceVariant.copy(.5f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = appColors.onPrimary,
                )
            }
        }
    }
}

private data class MoodLabels(val icon: Int, val title: Int, val hint: Int)

private val Mood.labels: MoodLabels
    get() = when (this) {
        Mood.LAUGH -> MoodLabels(R.string.mood_icon_laugh, R.string.mood_laugh, R.string.mood_laugh_hint)
        Mood.PUZZLE -> MoodLabels(R.string.mood_icon_puzzle, R.string.mood_puzzle, R.string.mood_puzzle_hint)
        Mood.ROMANCE -> MoodLabels(R.string.mood_icon_romance, R.string.mood_romance, R.string.mood_romance_hint)
        Mood.THRILLS -> MoodLabels(R.string.mood_icon_thrills, R.string.mood_thrills, R.string.mood_thrills_hint)
        Mood.RELAX -> MoodLabels(R.string.mood_icon_relax, R.string.mood_relax, R.string.mood_relax_hint)
        Mood.CRY -> MoodLabels(R.string.mood_icon_cry, R.string.mood_cry, R.string.mood_cry_hint)
        Mood.SURPRISE -> MoodLabels(R.string.mood_icon_surprise, R.string.mood_surprise, R.string.mood_surprise_hint)
    }
