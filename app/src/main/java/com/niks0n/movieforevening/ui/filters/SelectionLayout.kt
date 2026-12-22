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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.CatalogIllustration
import com.niks0n.movieforevening.ui.components.CatalogNotice
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.subheading

internal val CompactSelectionHeight = 660.dp

@Composable
internal fun SelectionLayout(
    title: String,
    selection: Selection?,
    solo: Boolean,
    online: Boolean,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Vertical = Arrangement.Top,
    pillButton: Boolean = false,
    content: @Composable (height: Dp) -> Unit,
) {
    val count = if (online || selection == null) null else LocalMovieText.current.samples.movies.count(selection::allows)

    BoxWithConstraints(modifier) {
        val height = maxHeight
        val compact = height < 750.dp
        val titleStyle = if (maxWidth >= 340.dp) subheading else MaterialTheme.typography.headlineMedium

        Column(Modifier.fillMaxSize()) {
            TopBar(
                label = title,
                back = onBack,
                titleStyle = titleStyle,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = if (compact) 0.dp else 6.dp),
                verticalArrangement = arrangement,
            ) {
                content(height)
            }
            if (online) {
                Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            } else {
                DemoStatus(count, onSettings)
            }
            Action(
                text = stringResource(if (solo) R.string.start_picking else R.string.get_code),
                icon = if (solo) Icons.Rounded.PlayArrow else AppIcons.Dialpad,
                enabled = selection != null && (online || count != 0),
                prominent = true,
                shape = if (pillButton) CircleShape else RoundedCornerShape(18.dp),
                textStyle = MaterialTheme.typography.titleMedium,
                click = onStart,
            )
            Spacer(
                modifier = Modifier.height(if (compact) 10.dp else 16.dp),
            )
        }
    }
}

@Composable
private fun DemoStatus(
    count: Int?,
    onSettings: () -> Unit,
) {
    val empty = count == 0
    val note = when {
        count == null -> stringResource(R.string.demo_catalog)
        empty -> stringResource(R.string.demo_empty)
        else -> stringResource(R.string.demo_preview, count, LocalMovieText.current.samples.movies.size)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(CircleShape)
            .clickable(
                onClickLabel = stringResource(R.string.catalog_settings),
                onClick = onSettings,
            )
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (empty) {
            CatalogIllustration(CatalogNotice.EMPTY, Modifier.size(50.dp, 40.dp))
        } else {
            Icon(
                imageVector = AppIcons.MovieFilter,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = appColors.secondary,
            )
        }
        Text(
            text = note,
            style = caption,
            color = if (empty) appColors.error else appColors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 7.dp)
                .weight(1f, fill = false),
        )
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = appColors.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}
