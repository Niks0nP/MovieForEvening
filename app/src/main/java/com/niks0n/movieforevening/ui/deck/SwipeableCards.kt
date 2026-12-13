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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.Symbol
import com.niks0n.movieforevening.ui.theme.Coral
import com.niks0n.movieforevening.ui.theme.Lime
import kotlin.math.abs
import kotlinx.coroutines.launch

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
    var offset by remember { mutableFloatStateOf(0f) }
    var busy by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(1) }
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
    Box(Modifier.fillMaxWidth().weight(1f).onSizeChanged { width = it.width }.pointerInput(movie.id) {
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
            if (!busy) offset += amount
        }
    }) {
        val shape = RoundedCornerShape(32.dp)
        next?.let { upcoming ->
            FilmFace(upcoming, demo, Modifier.fillMaxSize().graphicsLayer {
                val lifted = (abs(offset) / width).coerceIn(0f, 1f)
                scaleX = .935f + .065f * lifted
                scaleY = scaleX
                translationY = 12.dp.toPx() * (1f - lifted)
                alpha = .58f + .42f * lifted
            }.clip(shape))
        }
        Box(Modifier.fillMaxSize().graphicsLayer {
            translationX = offset
            rotationZ = 11 * offset / width
            translationY = -abs(offset) * .046f
        }.clip(shape).clickable { if (!busy) onDetails() }) {
            FilmFace(movie, demo, Modifier.fillMaxSize())
            for (like in listOf(false, true)) {
                val color = if (like) Lime else Coral
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val amount = (if (like) offset else -offset) / width
                    alpha = (amount / .23f).coerceIn(0f, 1f)
                }.background(color.copy(.18f)), contentAlignment = Alignment.Center) {
                    Symbol(if (like) AppIcons.Heart else AppIcons.Cross, color)
                }
            }
        }
    }
    VoteActions(onVote = { settle(it) }, onDetails = { if (!busy) onDetails() })
}
