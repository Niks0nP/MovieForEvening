package com.niks0n.movieforevening.ui.result

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.PreviewTheme
import com.niks0n.movieforevening.ui.artwork.Artwork
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.MovieDetails
import com.niks0n.movieforevening.ui.components.Settle
import com.niks0n.movieforevening.ui.components.behindDetails
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.facts
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.headline
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val RevealMillis = 1850f
private const val MatchChimeMillis = 135L
internal val Pop = CubicBezierEasing(.18f, 1.36f, .32f, 1f)

internal fun Float.phase(from: Int, to: Int): Float = ((this - from) / (to - from)).coerceIn(0f, 1f)

@Composable
internal fun MatchScreen(
    movie: Movie,
    lastCard: Boolean,
    onContinue: () -> Unit,
    playMatchSound: () -> Unit,
    finish: () -> Unit,
) {
    val preview = LocalInspectionMode.current
    var shown by rememberSaveable(movie.id) { mutableStateOf(preview) }
    val timeline = remember(movie.id) {
        Animatable(if (shown || !ValueAnimator.areAnimatorsEnabled()) RevealMillis else 0f)
    }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(movie.id) {
        if (!shown) {
            shown = true
            playMatchSound()
            // The higher note in match_confirm.wav lands after the opening click.
            launch {
                delay(MatchChimeMillis.milliseconds)
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
            if (timeline.value == 0f) {
                timeline.animateTo(RevealMillis, tween(RevealMillis.toInt(), easing = LinearEasing))
            }
        }
    }

    var detail by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .matchBackdrop(appColors)
            .behindDetails(detail),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .safeDrawingPadding()
                .widthIn(max = 530.dp)
                .fillMaxSize(),
        ) {
            val compact = maxHeight < 700.dp
            // Leave room for both action rows, even on a short phone.
            val reserved = if (compact) 370.dp else 428.dp
            val poster = minOf(maxWidth * .59f, ((maxHeight - reserved) * (2f / 3)).coerceIn(126.dp, 264.dp))
            val time = timeline.asState()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 22.dp, vertical = if (compact) 10.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                MatchTitle(time, compact)
                Spacer(
                    modifier = Modifier.height(if (compact) 14.dp else 28.dp),
                )
                Box(
                    modifier = Modifier
                        .width(poster)
                        .aspectRatio(2f / 3),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                val t = time.value
                                val p = Pop.transform(t.phase(45, 535))
                                scaleX = .72f + .28f * p
                                scaleY = scaleX
                                translationY = 62.dp.toPx() * (1f - p)
                                rotationZ = -7f * (1f - p)
                                alpha = t.phase(40, 175)
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                            },
                    ) {
                        PosterGlow(time)
                        Artwork(
                            movie = movie,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .clip(RoundedCornerShape(19.dp))
                                .clickable(onClickLabel = stringResource(R.string.details)) { detail = true },
                        )
                        FrameLights(time)
                    }
                    PairedHearts(time)
                }
                Spacer(
                    modifier = Modifier.height(if (compact) 26.dp else 34.dp),
                )
                Column(
                    modifier = Modifier
                        .rise(time, 180)
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = LocalMovieText.current.title(movie),
                        style = headline.copy(fontSize = if (compact) 25.sp else 29.sp, lineHeight = 32.sp),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = movie.facts(),
                        fontSize = 15.sp,
                        color = appColors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier.padding(top = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppIcons.Bookmark,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = appColors.secondary,
                        )
                        Text(
                            text = stringResource(R.string.saved_status),
                            modifier = Modifier.padding(start = 5.dp),
                            color = appColors.secondary,
                            fontSize = 14.sp,
                        )
                    }
                }
                Spacer(Modifier.weight(1.25f))
                Column(
                    modifier = Modifier
                        .padding(top = if (compact) 15.dp else 22.dp)
                        .rise(time, 265),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PickActions(
                        lastCard = lastCard,
                        onContinue = onContinue,
                        details = { detail = true },
                        finish = finish,
                    )
                }
            }
        }
    }
    if (detail) MovieDetails(movie) { detail = false }
}

private fun Modifier.rise(time: State<Float>, delay: Int) = graphicsLayer {
    val p = Settle.transform(time.value.phase(delay, delay + 340))
    alpha = p
    translationY = (1 - p) * 23.dp.toPx()
}

@Preview(locale = "ru")
@Composable
private fun MatchScreenPreview() {
    PreviewTheme {
        MatchScreen(
            movie = LocalMovieText.current.samples.movies.first(),
            lastCard = false,
            onContinue = {},
            playMatchSound = {},
            finish = {},
        )
    }
}
