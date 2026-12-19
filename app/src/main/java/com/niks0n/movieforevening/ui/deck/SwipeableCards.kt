package com.niks0n.movieforevening.ui.deck

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.Symbol
import com.niks0n.movieforevening.ui.theme.Coral
import com.niks0n.movieforevening.ui.theme.Ink
import com.niks0n.movieforevening.ui.theme.Lime
import kotlin.math.abs
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(32.dp)
// Rasterize the rounded corners together with the static poster before the card rotates.
private val FaceLayer = Modifier
    .fillMaxSize()
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .clip(CardShape)
private val SwipeOut = CubicBezierEasing(.26f, .52f, .52f, 1f)

@Composable
internal fun ColumnScope.SwipeableCards(
    movie: Movie,
    next: Movie?,
    demo: Boolean,
    active: Boolean,
    onVote: (Boolean) -> Unit,
    onDetails: () -> Unit,
    onExit: () -> Unit,
) {
    val isActive by rememberUpdatedState(active)
    val scope = rememberCoroutineScope()
    var offset by remember(movie.id) { mutableFloatStateOf(0f) }
    var busy by remember(movie.id) { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(1) }
    val openDetails = { if (isActive && !busy) onDetails() }
    fun settle(yes: Boolean?, velocity: Float = 0f) {
        if (busy || !isActive) return
        busy = true
        if (yes != null) onVote(yes)
        scope.launch {
            if (yes == null) {
                animate(offset, 0f, initialVelocity = velocity.coerceIn(-width * 2f, width * 2f),
                    animationSpec = spring(.74f, 520f)) { value, _ -> offset = value }
            } else {
                val target = width * if (yes) 1.53f else -1.53f
                val duration = (225 - 17 * abs(velocity) / width).toInt().coerceIn(125, 225)
                animate(offset, target, animationSpec = tween(duration, easing = SwipeOut)) { value, _ -> offset = value }
                onExit()
            }
            busy = false
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .pointerInput(movie.id) {
                val tracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking() },
                    onDragCancel = { settle(null) },
                    onDragEnd = {
                        val choice = if (abs(offset) >= width * .23f) offset > 0 else null
                        settle(choice, tracker.calculateVelocity().x)
                    }
                ) { change, amount ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (isActive && !busy) offset += amount
                }
            },
    ) {
        // Keep the preview's artwork, text layouts and Coil request when it moves to the front.
        for (depth in 1 downTo 0) {
            val front = depth == 0
            val film = if (front) movie else next ?: continue
            key(film.id) {
                val input = if (front) Modifier
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.details),
                        onClick = openDetails,
                    ) else Modifier.clearAndSetSemantics { }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (front) {
                                translationX = offset
                                rotationZ = 11 * offset / width
                                translationY = -abs(offset) * .046f
                            } else {
                                val lifted = (abs(offset) / width).coerceIn(0f, 1f)
                                scaleX = .935f + .065f * lifted
                                scaleY = scaleX
                                translationY = 12.dp.toPx() * (1f - lifted)
                                // Keep loading the preview. Only paint it when it can peek out from behind the front.
                                val covered = lifted == 0f && size.height * (1f - scaleY) / 2f >= translationY
                                alpha = if (covered) 0f else 1f
                            }
                        }
                        .then(input),
                ) {
                    FilmFace(
                        movie = film,
                        demo = demo,
                        modifier = FaceLayer,
                    )
                    if (front) {
                        VoteFeedback { offset / width }
                    } else {
                        // Dim an opaque card with a tint instead of alpha-blending an offscreen copy.
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.ModulateAlpha
                                    alpha = .42f * (1f - (abs(offset) / width).coerceAtMost(1f))
                                }
                                .background(Ink, CardShape),
                        )
                    }
                }
            }
        }
    }
    VoteActions(onVote = { settle(it) }, onDetails = openDetails)
}

@Composable
private fun VoteFeedback(displacement: () -> Float) {
    for (like in listOf(false, true)) {
        val color = if (like) Lime else Coral

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    val amount = displacement() * if (like) 1 else -1
                    alpha = (amount / .23f).coerceIn(0f, 1f)
                }
                .background(color.copy(.18f), CardShape),
            contentAlignment = Alignment.Center,
        ) {
            Symbol(if (like) AppIcons.Heart else AppIcons.Cross, color)
        }
    }
}
