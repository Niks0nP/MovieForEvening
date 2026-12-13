package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.Coral
import com.niks0n.movieforevening.ui.theme.Lilac
import com.niks0n.movieforevening.ui.theme.Muted
import com.niks0n.movieforevening.ui.theme.caption

@Composable
internal fun FiltersScreen(
    selection: Selection,
    solo: Boolean,
    configured: Boolean,
    onSelectionChange: (Selection) -> Unit,
    onMoreFilters: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = LocalMovieText.current.samples.movies.count(selection::allows)
    BoxWithConstraints(modifier) {
        val compact = maxHeight < 660.dp
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(if (solo) R.string.solo else R.string.new_room), onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = if (compact) 0.dp else 8.dp)) {
                FilterIntro(solo, compact)
                MoreFiltersRow(selection.filters, onMoreFilters)
                GenreOptions(selection, compact, onSelectionChange)
                DurationOptions(selection, compact, onSelectionChange)
            }
            CatalogStatus(configured, count, onSettings)
            Action(stringResource(if (solo) R.string.start_picking else R.string.get_code),
                if (solo) Icons.Rounded.PlayArrow else AppIcons.Dialpad,
                enabled = configured || count > 0, click = onStart)
            Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
        }
    }
}

@Composable
private fun FilterIntro(solo: Boolean, compact: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (solo) AppIcons.BookmarkBorder else AppIcons.Wifi, null, Modifier.size(22.dp), tint = Lilac)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(if (solo) R.string.likes_saved else R.string.same_wifi),
            color = Muted, style = caption)
    }
    Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
}

@Composable
private fun CatalogStatus(configured: Boolean, count: Int, onSettings: () -> Unit) {
    val empty = !configured && count == 0
    val note = when {
        configured -> stringResource(R.string.catalog_online_status)
        empty -> stringResource(R.string.demo_empty)
        else -> stringResource(R.string.demo_preview, count, LocalMovieText.current.samples.movies.size)
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(CircleShape)
        .clickable(onClickLabel = stringResource(R.string.catalog_settings), onClick = onSettings)
        .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (configured) AppIcons.CloudDone else AppIcons.MovieFilter, null,
            Modifier.size(18.dp), tint = if (empty) Coral else Lilac)
        Text(note, style = caption, color = if (empty) Coral else Muted, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 7.dp).weight(1f, fill = false))
        Icon(AppIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}
