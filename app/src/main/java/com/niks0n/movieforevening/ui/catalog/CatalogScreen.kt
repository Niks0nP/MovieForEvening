package com.niks0n.movieforevening.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.Lilac
import com.niks0n.movieforevening.ui.theme.Lime
import com.niks0n.movieforevening.ui.theme.Muted
import com.niks0n.movieforevening.ui.theme.Paper
import com.niks0n.movieforevening.ui.theme.Tile
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control

@Composable
internal fun CatalogScreen(online: Boolean, onSelect: (Boolean) -> Unit) {
    val count = LocalMovieText.current.samples.movies.size
    Column(
        Modifier.fillMaxWidth().selectableGroup().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CatalogOption(
            AppIcons.CloudDone, stringResource(R.string.catalog_online_status),
            stringResource(R.string.online_catalog_hint), online,
        ) { onSelect(true) }
        CatalogOption(
            AppIcons.MovieFilter, stringResource(R.string.demo_catalog),
            pluralStringResource(R.plurals.demo_catalog_hint, count, count), !online,
        ) { onSelect(false) }
    }
}

@Composable
private fun CatalogOption(icon: ImageVector, title: String, hint: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) Lilac.copy(alpha = .12f) else Tile)
            .border(1.dp, if (selected) Lilac else Tile, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = if (selected) Lilac else Muted)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = control, color = Paper)
            Text(hint, style = caption, color = Muted)
        }
        if (selected) Icon(AppIcons.Check, null, Modifier.size(20.dp), tint = Lime)
    }
}
