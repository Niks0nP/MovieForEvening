package com.niks0n.movieforevening.ui.deck

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.pressScale
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption

@Composable
internal fun VoteActions(onVote: (Boolean) -> Unit, onDetails: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 12.dp),
    ) {
        VoteButton(
            label = stringResource(R.string.skip),
            icon = AppIcons.Cross,
            fill = appColors.errorContainer,
            tint = appColors.onErrorContainer,
        ) { onVote(false) }
        VoteButton(
            label = stringResource(R.string.details),
            icon = AppIcons.Info,
            fill = appColors.surfaceContainer,
            tint = appColors.secondary,
            small = true,
        ) { onDetails() }
        VoteButton(
            label = stringResource(R.string.like),
            icon = AppIcons.Heart,
            fill = appColors.primaryContainer,
            tint = appColors.onPrimaryContainer,
        ) { onVote(true) }
    }
}

@Composable
private fun RowScope.VoteButton(
    label: String,
    icon: ImageVector,
    fill: Color,
    tint: Color,
    small: Boolean = false,
    click: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.height(68.dp),
            contentAlignment = Alignment.Center,
        ) {
            FilledIconButton(
                onClick = click,
                modifier = Modifier
                    .size(if (small) 54.dp else 68.dp)
                    .pressScale(source, .86f),
                interactionSource = source,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = fill),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(if (small) 26.dp else 33.dp),
                    tint = tint,
                )
            }
        }
        Text(
            text = label,
            modifier = Modifier
                .clearAndSetSemantics { }
                .padding(top = 6.dp),
            style = caption.copy(fontWeight = FontWeight.Bold),
            color = appColors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
