package com.niks0n.movieforevening.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.CinemaDuo
import com.niks0n.movieforevening.ui.components.Hint
import com.niks0n.movieforevening.ui.components.RoundIcon
import com.niks0n.movieforevening.ui.components.pressScale
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline

@Composable
internal fun HomeScreen(
    online: Boolean,
    onSaved: () -> Unit,
    onSettings: () -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onSolo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val compact = maxHeight < 670.dp
        val showDemo = maxWidth >= 310.dp && !online
        val posterHeight = (maxHeight * if (compact) .285f else .33f).coerceIn(145.dp, 280.dp)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                .padding(bottom = if (compact) 6.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(33.dp), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(57.dp))
                }
                Text(stringResource(R.string.app_name), Modifier.padding(start = 7.dp).weight(1f),
                    style = headline.copy(fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-1).sp),
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                RoundIcon(AppIcons.BookmarkBorder, stringResource(R.string.saved_titles), click = onSaved)
                Spacer(Modifier.width(8.dp))
                val source = remember { MutableInteractionSource() }
                Row(
                    Modifier.heightIn(min = 48.dp).pressScale(source).background(appColors.surfaceContainer, CircleShape)
                        .clickable(interactionSource = source, indication = null,
                            onClickLabel = stringResource(R.string.catalog_settings), onClick = onSettings)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showDemo) {
                        Text(stringResource(R.string.demo), style = MaterialTheme.typography.labelMedium, color = appColors.secondary)
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(AppIcons.Tune, stringResource(R.string.catalog_settings), Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            CinemaDuo(Modifier.fillMaxWidth().height(posterHeight))
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
            Text(stringResource(R.string.home_title), style = headline.copy(
                fontSize = if (compact) 37.sp else 44.sp, lineHeight = if (compact) 38.sp else 45.sp,
                letterSpacing = (-1.6).sp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(if (compact) 10.dp else 14.dp))
            Hint(stringResource(R.string.home_hint))
            Spacer(Modifier.weight(1.3f))
            Spacer(Modifier.height(if (compact) 18.dp else 24.dp))
            Action(stringResource(R.string.create_room), AppIcons.Pair) { onCreate() }
            Spacer(Modifier.height(10.dp))
            Action(stringResource(R.string.join_by_code), AppIcons.Dialpad, false, click = onJoin)
            TextButton(onSolo, Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(top = 4.dp)) {
                Icon(AppIcons.Person, null, Modifier.size(20.dp), tint = appColors.secondary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.choose_solo), style = control.copy(fontSize = 16.sp), color = appColors.secondary)
            }
        }
    }
}
