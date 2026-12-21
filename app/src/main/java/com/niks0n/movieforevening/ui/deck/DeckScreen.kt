package com.niks0n.movieforevening.ui.deck

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.ScreenPreview
import com.niks0n.movieforevening.ui.components.MovieDetails
import com.niks0n.movieforevening.ui.components.Settle
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.components.behindDetails
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.lilacTint

@Composable
internal fun DeckScreen(
    movies: List<Movie>,
    position: Int,
    active: Boolean,
    solo: Boolean,
    demo: Boolean,
    onSwipe: (String, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Let a departing card finish its animation unless a match interrupts it.
    var index by remember { mutableIntStateOf(position) }
    val currentPosition by rememberUpdatedState(position)
    val isActive by rememberUpdatedState(active)
    LaunchedEffect(active) { if (active) index = position }
    val movie = movies.getOrNull(index) ?: return
    var detail by remember(movie.id) { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.behindDetails(detail && active),
    ) {
        val short = maxHeight < 525.dp

        Column(
            modifier = if (short) Modifier
                .verticalScroll(rememberScrollState())
                .height(570.dp) else Modifier.fillMaxSize(),
        ) {
            TopBar(
                label = stringResource(if (solo) R.string.solo else R.string.together),
                back = onBack,
            ) {
                Text(
                    text = stringResource(R.string.deck_position, index + 1, movies.size),
                    style = control,
                    color = appColors.secondary,
                    modifier = Modifier
                        .background(appColors.lilacTint, CircleShape)
                        .padding(vertical = 7.dp, horizontal = 14.dp),
                )
            }
            DeckProgress(index, movies.size)
            SwipeableCards(
                movie = movie,
                next = movies.getOrNull(index + 1),
                demo = demo,
                active = active,
                onVote = { onSwipe(movie.id, it) },
                onDetails = { detail = true },
                onExit = { if (isActive) index = currentPosition },
            )
        }
    }
    if (detail && active) MovieDetails(movie) { detail = false }
}

@Composable
private fun DeckProgress(index: Int, total: Int) {
    val progress = animateFloatAsState(
        (index + 1f) / total,
        tween(240, easing = Settle),
        label = "Deck progress",
    )
    val colors = appColors

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp, bottom = 13.dp)
            .height(5.dp)
            .graphicsLayer(),
    ) {
        val segments = if (total <= 10) total else 1
        val gap = 5.dp.toPx()
        val width = (size.width - gap * (segments - 1)) / segments
        repeat(segments) { i ->
            val start = Offset(i * (width + gap), 0f)
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(colors.outlineVariant, start, size.copy(width = width), radius)
            val filled = (progress.value * segments - i).coerceIn(0f, 1f)
            if (filled > 0) drawRoundRect(colors.secondary, start, size.copy(width = width * filled), radius)
        }
    }
}

@Preview(locale = "ru")
@Composable
private fun DeckScreenPreview() {
    ScreenPreview(Page.DECK) { frame ->
        DeckScreen(
            movies = LocalMovieText.current.samples.movies.take(5),
            position = 0,
            active = true,
            solo = false,
            demo = true,
            onSwipe = { _, _ -> },
            onBack = {},
            modifier = frame,
        )
    }
}
