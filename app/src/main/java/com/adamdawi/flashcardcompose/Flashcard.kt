/*
 * Swipe portion of FlashcardCompose, Copyright (c) 2025 Adam Dawidziuk, MIT.
 * https://github.com/AdamDawi/FlashcardCompose/blob/7d6fad79baf6420a84eaa42bcccecace908877c9/app/src/main/java/com/adamdawi/flashcardcompose/Flashcard.kt
 * License: app/src/main/assets/licenses/flashcardcompose.txt
 *
 * Adapted for a keyed deck with custom card faces, tap handling and vote controls.
 */
package com.adamdawi.flashcardcompose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

private val SwipeOut = CubicBezierEasing(.26f, .52f, .52f, 1f)

@Composable
internal fun rememberFlashcardState(
    cardKey: Any,
    swipeThreshold: Float,
    onSwipe: (Boolean) -> Unit,
    onExit: () -> Unit,
): FlashcardState = key(cardKey) {
    val scope = rememberCoroutineScope()
    val vote by rememberUpdatedState(onSwipe)
    val exit by rememberUpdatedState(onExit)
    remember(swipeThreshold) {
        FlashcardState(scope, swipeThreshold, { vote(it) }, { exit() })
    }
}

internal class FlashcardState(
    private val scope: CoroutineScope,
    private val swipeThreshold: Float,
    private val onSwipe: (Boolean) -> Unit,
    private val onExit: () -> Unit,
) {
    var offset by mutableStateOf(Offset.Zero)
        private set
    internal var width by mutableIntStateOf(1)
    val displacement get() = offset.x / width
    val reveal get() = (offset.getDistance() / width).coerceAtMost(1f)
    private var returning: Job? = null
    private var dragging = false
    private var exiting = false
    val canTap get() = !dragging && !exiting && returning?.isActive != true

    internal fun startDrag() {
        if (exiting) return
        returning?.cancel()
        dragging = true
    }

    internal fun dragBy(delta: Offset) {
        // Update both axes together, without launching a coroutine for each pointer event.
        if (dragging) offset += delta
    }

    internal fun finishDrag(velocity: Offset, cancelled: Boolean = false) {
        if (!dragging) return
        dragging = false
        if (!cancelled && abs(displacement) >= swipeThreshold) {
            dismiss(offset.x > 0, velocity.x)
            return
        }
        val limit = width * 2f
        returning = scope.launch {
            Animatable(offset, Offset.VectorConverter).animateTo(
                targetValue = Offset.Zero,
                initialVelocity = Offset(velocity.x.coerceIn(-limit, limit), velocity.y.coerceIn(-limit, limit)),
                animationSpec = spring(.74f, 520f),
            ) { offset = value }
        }
    }

    fun swipe(right: Boolean) {
        if (canTap) dismiss(right, 0f)
    }

    private fun dismiss(right: Boolean, speedX: Float) {
        exiting = true
        // Publish the choice immediately so a match can interrupt the exit animation.
        onSwipe(right)
        val target = offset.copy(x = width * if (right) 1.53f else -1.53f)
        val duration = (225 - 17 * abs(speedX) / width).toInt().coerceIn(125, 225)
        scope.launch {
            Animatable(offset, Offset.VectorConverter).animateTo(
                targetValue = target,
                animationSpec = tween(duration, easing = SwipeOut),
            ) { offset = value }
            onExit()
        }
    }
}

@Composable
internal fun Flashcard(
    state: FlashcardState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    // Keep pointer coordinates relative to the stationary deck, even when the face rotates.
    Box(
        modifier = modifier
            .onSizeChanged { state.width = it.width.coerceAtLeast(1) }
            .pointerInput(state, enabled) {
                if (!enabled) return@pointerInput
                val tracker = VelocityTracker()
                try {
                    detectDragGestures(
                        onDragStart = {
                            tracker.resetTracking()
                            state.startDrag()
                        },
                        onDragEnd = {
                            val velocity = tracker.calculateVelocity()
                            state.finishDrag(Offset(velocity.x, velocity.y))
                        },
                        onDragCancel = { state.finishDrag(Offset.Zero, cancelled = true) },
                    ) { change, dragAmount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        state.dragBy(dragAmount)
                    }
                } finally {
                    // A change of screen can cancel pointerInput while a finger is down.
                    state.finishDrag(Offset.Zero, cancelled = true)
                }
            },
        content = content,
    )
}
