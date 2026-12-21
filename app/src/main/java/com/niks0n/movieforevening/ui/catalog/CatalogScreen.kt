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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.ThemeMode
import com.niks0n.movieforevening.ui.SecondaryPagePreview
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.SectionLabel
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.lilacTint

@Composable
internal fun CatalogScreen(
    online: Boolean,
    onSelect: (Boolean) -> Unit,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
) {
    val count = LocalMovieText.current.samples.movies.size
    SectionLabel(stringResource(R.string.appearance), compact = true)
    ThemePicker(themeMode, onThemeChange)
    SectionLabel(stringResource(R.string.catalog))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CatalogOption(
            icon = AppIcons.CloudDone,
            title = stringResource(R.string.catalog_online_status),
            hint = stringResource(R.string.online_catalog_hint),
            selected = online,
        ) { onSelect(true) }
        CatalogOption(
            icon = AppIcons.MovieFilter,
            title = stringResource(R.string.demo_catalog),
            hint = pluralStringResource(R.plurals.demo_catalog_hint, count, count),
            selected = !online,
        ) { onSelect(false) }
    }
}

@Composable
private fun CatalogOption(
    icon: ImageVector,
    title: String,
    hint: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) appColors.lilacTint else appColors.surfaceContainer)
            .border(
                1.dp,
                if (selected) appColors.secondary else appColors.surfaceContainer,
                shape,
            )
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = if (selected) appColors.secondary else appColors.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = control,
                color = appColors.onSurface,
            )
            Text(
                text = hint,
                style = caption,
                color = appColors.onSurfaceVariant,
            )
        }
        if (selected) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = appColors.primary,
            )
        }
    }
}

@Preview(locale = "ru")
@Composable
private fun CatalogScreenPreview() {
    SecondaryPagePreview(Page.CATALOG) {
        CatalogScreen(
            online = true,
            onSelect = {},
            themeMode = ThemeMode.SYSTEM,
            onThemeChange = {},
        )
    }
}
