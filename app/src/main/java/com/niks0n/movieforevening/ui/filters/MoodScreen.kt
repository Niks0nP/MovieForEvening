package com.niks0n.movieforevening.ui.filters

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.MoodChoice
import com.niks0n.movieforevening.ui.ScreenPreview
import com.niks0n.movieforevening.ui.components.SelectionIndicator
import com.niks0n.movieforevening.ui.components.selectionSurface
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control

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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectionSurface(selected)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(labels.icon),
            contentDescription = null,
            modifier = Modifier.size(32.dp),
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
        SelectionIndicator(selected)
    }
}

private data class MoodLabels(
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
    @param:StringRes val hint: Int,
)

private val Mood.labels: MoodLabels
    get() = when (this) {
        Mood.LAUGH -> MoodLabels(R.drawable.mood_laugh, R.string.mood_laugh, R.string.mood_laugh_hint)
        Mood.PUZZLE -> MoodLabels(R.drawable.mood_puzzle, R.string.mood_puzzle, R.string.mood_puzzle_hint)
        Mood.ROMANCE -> MoodLabels(R.drawable.mood_romance, R.string.mood_romance, R.string.mood_romance_hint)
        Mood.THRILLS -> MoodLabels(R.drawable.mood_thrills, R.string.mood_thrills, R.string.mood_thrills_hint)
        Mood.RELAX -> MoodLabels(R.drawable.mood_relax, R.string.mood_relax, R.string.mood_relax_hint)
        Mood.CRY -> MoodLabels(R.drawable.mood_cry, R.string.mood_cry, R.string.mood_cry_hint)
        Mood.SURPRISE -> MoodLabels(R.drawable.mood_surprise, R.string.mood_surprise, R.string.mood_surprise_hint)
    }

@Preview(locale = "ru")
@Composable
private fun MoodScreenPreview() {
    ScreenPreview(Page.MOODS) { frame ->
        MoodScreen(
            choice = null,
            solo = true,
            online = true,
            onChoose = {},
            onSettings = {},
            onBack = {},
            onStart = {},
            modifier = frame,
        )
    }
}
