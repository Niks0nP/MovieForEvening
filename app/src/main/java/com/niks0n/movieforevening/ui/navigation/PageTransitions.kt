package com.niks0n.movieforevening.ui.navigation

import android.animation.ValueAnimator
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.niks0n.movieforevening.ui.components.Settle
import com.niks0n.movieforevening.ui.theme.appColors
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Both pages stay composed while moving. Only the current destination may receive input. */
private val outgoing = Modifier.clearAndSetSemantics { }.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}

@Composable
internal fun PageTransitions(
    page: Page,
    preview: Page?,
    back: () -> Unit,
    content: @Composable (Page) -> Unit,
) {
    val state = remember { SeekableTransitionState(page) }
    val motion = rememberTransition(state, label = "Navigation")
    val current by rememberUpdatedState(page)
    val scope = rememberCoroutineScope()
    val enabled = ValueAnimator.areAnimatorsEnabled()
    LaunchedEffect(page, enabled) {
        // A fast local load or a match on the final card shouldn't flash a spinner.
        if (page == Page.LOADING || page == Page.FINISHING) delay(150.milliseconds)
        if (enabled) state.animateTo(page) else state.snapTo(page)
    }

    PredictiveBackHandler(enabled = page != Page.HOME) { events ->
        val start = current
        val canSeek = enabled && preview != null && state.currentState == start && state.targetState == start
        try {
            events.collect { event ->
                if (canSeek && current == start) state.seekTo(event.progress * .62f, preview!!)
            }
            // A peer may have matched or joined while the gesture was in progress.
            if (current == start) back()
        } catch (cancelled: CancellationException) {
            if (canSeek && current == start && state.targetState != start) {
                scope.launch { if (current == start) state.animateTo(start, tween(190, easing = Settle)) }
            }
            throw cancelled
        }
    }

    motion.AnimatedContent(
        modifier = Modifier.fillMaxSize(),
        transitionSpec = { navigationMotion() },
        contentAlignment = Alignment.TopCenter
    ) { screen ->
        // The root Surface already fills the window. Only moving pages need their own background.
        val backdrop = if (motion.currentState != motion.targetState || motion.isRunning)
            Modifier.background(appColors.background) else Modifier
        Box(Modifier.fillMaxSize().then(backdrop).then(if (screen == page) Modifier else outgoing),
            contentAlignment = Alignment.TopCenter) {
            content(screen)
        }
    }
}

private fun AnimatedContentTransitionScope<Page>.navigationMotion(): ContentTransform {
    val push = tween<androidx.compose.ui.unit.IntOffset>(355, easing = Settle)
    val pop = tween<androidx.compose.ui.unit.IntOffset>(310, easing = FastOutSlowInEasing)
    val recede = scaleOut(tween(265, easing = Settle), targetScale = .958f) + fadeOut(tween(225))
    val restore = scaleIn(tween(310, easing = Settle), initialScale = .958f) + fadeIn(tween(230))
    val dismiss = fadeOut(tween(165, delayMillis = 100))
    val change = when {
        targetState == Page.MATCH ->
            fadeIn(tween(155)) togetherWith (scaleOut(tween(190), .90f) + fadeOut(tween(160)))
        targetState == Page.CATALOG || targetState == Page.EXTRA_FILTERS ->
            (slideInVertically(push) { it / 5 } + fadeIn(tween(220))) togetherWith recede
        initialState == Page.CATALOG || initialState == Page.EXTRA_FILTERS ->
            (restore togetherWith (slideOutVertically(pop) { it / 4 } + dismiss)).apply { targetContentZIndex = -1f }
        targetState == Page.HOME || targetState == Page.FILTERS && initialState != Page.HOME ||
            targetState == Page.MOODS && initialState != Page.FILTERS ||
            targetState == Page.JOIN && initialState != Page.HOME -> {
            val enter = restore + slideInHorizontally(pop) { -it / 7 }
            val exit = slideOutHorizontally(pop) { it * 3 / 4 } + dismiss
            (enter togetherWith exit).apply { targetContentZIndex = -1f }
        }
        targetState == Page.DECK || targetState == Page.RESULT || targetState == Page.RECAP -> {
            val enter = slideInVertically(push) { it / 14 } + scaleIn(tween(360, easing = Settle), .92f)
            (enter + fadeIn(tween(205))) togetherWith recede
        }
        targetState == Page.LOADING || targetState == Page.FINISHING || targetState == Page.ERROR ->
            (fadeIn(tween(180)) + slideInVertically(push) { it / 28 }) togetherWith fadeOut(tween(165))
        else -> {
            val enter = slideInHorizontally(push) { it * 2 / 3 } + fadeIn(tween(200))
            enter togetherWith (recede + slideOutHorizontally(push) { -it / 7 })
        }
    }
    return change.using(null)
}
