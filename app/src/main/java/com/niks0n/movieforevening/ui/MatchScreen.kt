package com.niks0n.movieforevening

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.*

private const val RevealMillis = 1850f
private val Pop = CubicBezierEasing(.18f, 1.36f, .32f, 1f)

internal fun Float.phase(from: Int, to: Int): Float = ((this - from) / (to - from)).coerceIn(0f, 1f)

@Composable
internal fun MatchScreen(movie: Movie, lastCard: Boolean, onContinue: () -> Unit, finish: () -> Unit) {
    var shown by rememberSaveable(movie.id) { mutableStateOf(false) }
    val timeline = remember(movie.id) {
        Animatable(if (shown || !ValueAnimator.areAnimatorsEnabled()) RevealMillis else 0f)
    }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(movie.id) {
        if (!shown) {
            shown = true
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            if (timeline.value == 0f) {
                timeline.animateTo(RevealMillis, tween(RevealMillis.toInt(), easing = LinearEasing))
            }
        }
    }

    var detail by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().matchBackdrop(), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.safeDrawingPadding().widthIn(max = 530.dp).fillMaxSize()) {
            val compact = maxHeight < 700.dp
            // Leave room for both action rows, even on a short phone.
            val reserved = if (compact) 370.dp else 428.dp
            val poster = minOf(maxWidth * .59f, ((maxHeight - reserved) * (2f / 3)).coerceIn(126.dp, 264.dp))
            val time = timeline.asState()
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                    .padding(horizontal = 22.dp, vertical = if (compact) 10.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.weight(1f))
                MatchTitle(time, compact)
                Spacer(Modifier.height(if (compact) 14.dp else 28.dp))
                Box(Modifier.width(poster).aspectRatio(2f / 3), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.matchParentSize().graphicsLayer {
                        val t = time.value
                        val p = Pop.transform(t.phase(45, 535))
                        scaleX = .72f + .28f * p
                        scaleY = scaleX
                        translationY = 62.dp.toPx() * (1f - p)
                        rotationZ = -7f * (1f - p)
                        alpha = t.phase(40, 175)
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }) {
                        PosterGlow(time)
                        Artwork(movie, Modifier.fillMaxSize().padding(4.dp)
                            .clip(RoundedCornerShape(19.dp)).clickable(onClickLabel = stringResource(R.string.details)) { detail = true })
                        FrameLights(time)
                    }
                    PairedHearts(time)
                }
                Spacer(Modifier.height(if (compact) 26.dp else 34.dp))
                Column(
                    Modifier.rise(time, 180).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(LocalMovieText.current.title(movie), style = headline.copy(fontSize = if (compact) 25.sp else 29.sp, lineHeight = 32.sp),
                        textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(movie.facts(), fontSize = 15.sp, color = Muted, textAlign = TextAlign.Center)
                    Row(Modifier.padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.Bookmark, null, Modifier.size(16.dp), tint = Lilac)
                        Text(stringResource(R.string.saved_status), Modifier.padding(start = 5.dp), color = Lilac, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.weight(1.25f))
                Column(Modifier.padding(top = if (compact) 15.dp else 22.dp).rise(time, 265),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    PickActions(lastCard, onContinue, { detail = true }, finish)
                }
            }
        }
    }
    if (detail) Details(movie) { detail = false }
}

private fun Modifier.rise(time: State<Float>, delay: Int) = graphicsLayer {
    val p = Settle.transform(time.value.phase(delay, delay + 340))
    alpha = p
    translationY = (1 - p) * 23.dp.toPx()
}

@Composable
private fun MatchTitle(time: State<Float>, compact: Boolean) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val em = minOf(maxWidth * .223f, if (compact) 62.dp else 88.dp)
        val type = with(density) { em.toSp() }
        Text(
            stringResource(R.string.match_title),
            modifier = Modifier.semantics { heading() }.graphicsLayer {
                val p = Pop.transform(time.value.phase(0, 410))
                alpha = time.value.phase(0, 115)
                scaleX = .57f + .43f * p
                scaleY = scaleX
                rotationZ = -4f - (1 - p) * 6f
                translationY = 14.dp.toPx() * (1 - p)
            },
            maxLines = 1, softWrap = false,
            style = TextStyle(
                fontFamily = GlyanemFont, fontWeight = FontWeight(1000), fontStyle = FontStyle.Italic,
                fontSize = type, lineHeight = type * 1.08f, letterSpacing = type * -.055f,
                brush = Brush.verticalGradient(listOf(Color(0xFFF9FFDA), Lime, Color(0xFFADEA50))),
                shadow = Shadow(Color(0xFF8559D9), Offset(0f, with(density) { 3.dp.toPx() }), 1f)
            )
        )
    }
}

@Composable
private fun PairedHearts(time: State<Float>) {
    Box(Modifier.offset(y = 15.dp), contentAlignment = Alignment.Center) {
        for (side in listOf(-1, 1)) {
            val color = if (side < 0) Lilac else Lime
            val shape = RoundedCornerShape(13.dp)
            Box(
                Modifier.size(42.dp).graphicsLayer {
                    val p = Pop.transform(time.value.phase(265, 735))
                    alpha = time.value.phase(265, 410)
                    scaleX = .35f + .65f * p
                    scaleY = scaleX
                    rotationZ = side * (13f + 32f * (1f - p))
                    translationX = side * (17.dp.toPx() + 94.dp.toPx() * (1f - p))
                    translationY = -34.dp.toPx() * (1f - p)
                }.background(color, shape).border(2.dp, Ink, shape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Favorite, null, Modifier.size(23.dp), tint = Ink) }
        }
    }
}
