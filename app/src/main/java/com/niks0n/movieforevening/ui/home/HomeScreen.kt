package com.niks0n.movieforevening.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.ScreenPreview
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.Hint
import com.niks0n.movieforevening.ui.components.RoundIcon
import com.niks0n.movieforevening.ui.components.pressScale
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.theme.DarkColors
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.appLetterSpacing
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline
import com.niks0n.movieforevening.ui.theme.isLight

private val HomeNight = DarkColors.copy(
    background = Color(0xFF181522),
    primaryContainer = Color(0xFFD5F588),
    onPrimaryContainer = Color(0xFF222A14),
    secondaryContainer = Color(0xFF393155),
    surfaceContainer = Color(0xFF2E293D),
    surface = Color(0xFF2B273B),
    onSurfaceVariant = Color(0xFFC9C1DB),
)

// Paint behind the system bars too, without changing the other pages' theme.
internal fun Modifier.homeBackdrop(colors: ColorScheme) = drawWithCache {
    val light = colors.isLight
    val glow = Brush.radialGradient(
        colors = if (light) listOf(Color(0xFFEDE4FF), colors.background)
        else listOf(Color(0xFF42365A), HomeNight.background),
        center = Offset(size.width / 2f, size.height * .30f),
        radius = size.minDimension * .73f,
    )
    onDrawBehind { drawRect(glow) }
}

private fun Modifier.seatedShadow(light: Boolean) = drawWithCache {
    val radius = size.width / 2f
    val ink = if (light) Color(0xFF392342) else Color(0xFF080511)
    val strength = if (light) .24f else .72f
    val shadow = Brush.radialGradient(
        0f to ink,
        .40f to ink.copy(alpha = .85f),
        .72f to ink.copy(alpha = .40f),
        1f to ink.copy(alpha = 0f),
        center = Offset.Zero,
        radius = radius,
    )
    onDrawBehind {
        // A shared soft shadow, plus a tighter contact shadow under each character.
        fun cast(x: Float, y: Float, width: Float, depth: Float) {
            withTransform({
                translate(size.width * x, size.height * y)
                scale(width, depth, pivot = Offset.Zero)
            }) {
                drawCircle(shadow, radius, Offset.Zero, alpha = strength)
            }
        }
        // The feet sit just above the lower transparent margin of the artwork.
        cast(.50f, .974f, .94f, .105f)
        cast(.31f, .966f, .43f, .040f)
        cast(.69f, .966f, .42f, .040f)
    }
}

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
    MaterialTheme(colorScheme = if (appColors.isLight) appColors else HomeNight) {
        BoxWithConstraints(modifier) {
            val compact = maxHeight < 720.dp || maxWidth < 310.dp
            val showDemo = !online && maxWidth >= 310.dp
            val artwork = painterResource(R.drawable.home_wolf_sheep)
            val artRatio = artwork.intrinsicSize.width / artwork.intrinsicSize.height
            // Leave room for the header, two lines of title and all three actions on short screens.
            val artHeight = minOf(maxHeight * .32f, maxHeight - 410.dp)
                .coerceIn(120.dp, 280.dp)
                .coerceAtMost(maxWidth / artRatio)
            val buttonHeight = (maxHeight * .10f).coerceIn(58.dp, 78.dp)
            val gap = if (compact) 9.dp else 12.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(bottom = gap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HomeHeader(
                    showDemo = showDemo,
                    onSaved = onSaved,
                    onSettings = onSettings,
                    modifier = Modifier.fillMaxWidth().heightIn(min = if (compact) 56.dp else 68.dp),
                )
                Spacer(Modifier.weight(1f))
                Image(
                    painter = artwork,
                    contentDescription = null,
                    modifier = Modifier
                        .size(width = artHeight * artRatio, height = artHeight)
                        .seatedShadow(appColors.isLight),
                )
                Spacer(Modifier.height(if (compact) 12.dp else 20.dp))
                Text(
                    text = stringResource(R.string.home_title),
                    style = headline.copy(
                        fontSize = if (compact) 40.sp else 48.sp,
                        lineHeight = if (compact) 41.sp else 49.sp,
                        letterSpacing = appLetterSpacing(-1.35f),
                    ),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(gap))
                Hint(stringResource(R.string.home_hint))
                Spacer(Modifier.weight(1.3f))
                Spacer(Modifier.height(if (compact) 14.dp else 20.dp))
                HomeAction(
                    text = stringResource(R.string.create_room),
                    image = R.drawable.home_seats,
                    height = buttonHeight,
                    background = appColors.primaryContainer,
                    foreground = appColors.onPrimaryContainer,
                    click = onCreate,
                )
                Spacer(Modifier.height(gap))
                HomeAction(
                    text = stringResource(R.string.join_by_code),
                    image = R.drawable.home_ticket,
                    height = buttonHeight,
                    background = if (appColors.isLight) Color(0xFFE1D6FB) else appColors.secondaryContainer,
                    click = onJoin,
                )
                Spacer(Modifier.height(gap))
                HomeAction(
                    text = stringResource(R.string.choose_solo),
                    image = R.drawable.home_popcorn,
                    height = buttonHeight,
                    background = if (appColors.isLight) appColors.surfaceContainer else appColors.surface,
                    click = onSolo,
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(showDemo: Boolean, onSaved: () -> Unit, onSettings: () -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.requiredSize(74.dp),
            )
        }
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.padding(start = 8.dp).weight(1f),
            style = headline.copy(fontSize = 29.sp, lineHeight = 30.sp, letterSpacing = appLetterSpacing(-1f)),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        RoundIcon(
            icon = AppIcons.BookmarkBorder,
            label = stringResource(R.string.saved_titles),
            click = onSaved,
        )
        Spacer(Modifier.width(8.dp))
        val label = stringResource(R.string.catalog_settings)
        if (showDemo) {
            Button(
                onClick = onSettings,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = appColors.surfaceContainer,
                    contentColor = appColors.onSurface,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                Text(stringResource(R.string.demo), style = MaterialTheme.typography.labelMedium, color = appColors.secondary)
                Spacer(Modifier.width(8.dp))
                Icon(AppIcons.Tune, contentDescription = label, modifier = Modifier.size(22.dp))
            }
        } else {
            RoundIcon(icon = AppIcons.Tune, label = label, click = onSettings)
        }
    }
}

@Composable
private fun HomeAction(
    text: String,
    @DrawableRes image: Int,
    height: Dp,
    background: Color,
    foreground: Color = appColors.onSurface,
    click: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Button(
        onClick = click,
        modifier = Modifier.fillMaxWidth().heightIn(min = height).pressScale(source),
        interactionSource = source,
        shape = RoundedCornerShape(height * .30f),
        colors = ButtonDefaults.buttonColors(containerColor = background, contentColor = foreground),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Image(
            painter = painterResource(image),
            contentDescription = null,
            modifier = Modifier.size(height * .72f),
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
            style = control.copy(fontSize = if (height < 68.dp) 17.sp else 20.sp, lineHeight = 24.sp),
        )
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = foreground.copy(alpha = .87f),
        )
    }
}

@Preview(locale = "ru")
@Composable
private fun HomeScreenPreview() {
    ScreenPreview(Page.HOME) { frame ->
        HomeScreen(
            online = true,
            onSaved = {},
            onSettings = {},
            onCreate = {},
            onJoin = {},
            onSolo = {},
            modifier = frame,
        )
    }
}
