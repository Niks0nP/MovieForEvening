package com.niks0n.movieforevening.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline
import com.niks0n.movieforevening.ui.theme.subheading

@Composable
internal fun TopBar(
    label: String,
    back: () -> Unit,
    titleStyle: TextStyle = subheading,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIcon(
            icon = AppIcons.Back,
            label = stringResource(R.string.back),
            click = back,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = titleStyle,
        )
        trailing()
    }
}

@Composable
internal fun RoundIcon(
    icon: ImageVector,
    label: String,
    tint: Color = appColors.onSurface,
    click: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }

    IconButton(
        onClick = click,
        modifier = Modifier
            .size(48.dp)
            .pressScale(source, .87f)
            .background(appColors.surfaceContainer, CircleShape),
        interactionSource = source,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(23.dp),
        )
    }
}

@Composable
internal fun Symbol(icon: ImageVector, tint: Color = appColors.primary) {
    Box(
        modifier = Modifier
            .size(78.dp)
            .background(tint.copy(.12f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(38.dp),
        )
    }
}

@Composable
internal fun Title(text: String) {
    Text(
        text = text,
        style = headline,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp),
    )
}

@Composable
internal fun Hint(text: String, center: Boolean = true) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = appColors.onSurfaceVariant,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )
}

@Composable
internal fun Action(
    text: String,
    icon: ImageVector? = null,
    main: Boolean = true,
    enabled: Boolean = true,
    prominent: Boolean = false,
    textStyle: TextStyle = control,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = if (main) appColors.primaryContainer else appColors.surfaceContainer,
        contentColor = if (main) appColors.onPrimaryContainer else appColors.onSurface,
    ),
    click: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }

    Button(
        onClick = click,
        enabled = enabled,
        shape = if (prominent) RoundedCornerShape(18.dp) else CircleShape,
        interactionSource = source,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
        colors = colors,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (prominent) 62.dp else 58.dp)
            .pressScale(source),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(if (prominent) 32.dp else 23.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = textStyle,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun CinemaDuo(modifier: Modifier) {
    Image(
        painter = painterResource(R.drawable.evening_duo),
        contentDescription = null,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun SectionLabel(text: String, compact: Boolean = false) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = if (compact) 10.dp else 22.dp,
                bottom = if (compact) 6.dp else 10.dp,
            ),
        style = subheading,
    )
}
