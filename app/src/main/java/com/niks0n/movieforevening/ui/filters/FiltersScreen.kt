package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.limeTint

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
    SelectionLayout(
        title = stringResource(if (solo) R.string.solo else R.string.new_room),
        selection = selection,
        solo = solo,
        online = online,
        onSettings = onSettings,
        onBack = onBack,
        onStart = onStart,
        modifier = modifier,
    ) { height ->
        val compact = height < CompactSelectionHeight
        FilterIntro(solo, compact)
        MoodButton(onMoods)
        Spacer(Modifier.height(8.dp))
        MoreFiltersRow(selection.filters, onMoreFilters)
        GenreOptions(selection, compact, onSelectionChange)
        DurationOptions(selection, compact, onSelectionChange)
    }
}

@Composable
private fun FilterIntro(solo: Boolean, compact: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (solo) AppIcons.BookmarkBorder else AppIcons.Wifi, null, Modifier.size(22.dp), tint = appColors.secondary)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(if (solo) R.string.likes_saved else R.string.same_wifi),
            color = appColors.onSurfaceVariant, style = caption)
    }
    Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
}

@Composable
private fun MoodButton(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(appColors.limeTint)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(AppIcons.Sparkles, null, tint = appColors.primary)
        Text(stringResource(R.string.pick_by_mood), Modifier.weight(1f).padding(horizontal = 12.dp),
            style = control, color = appColors.primary)
        Icon(AppIcons.ChevronRight, null, tint = appColors.primary, modifier = Modifier.size(20.dp))
    }
}
