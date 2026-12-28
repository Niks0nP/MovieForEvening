package com.niks0n.movieforevening.ui.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.adamdawi.flashcardcompose.Flashcard
import com.adamdawi.flashcardcompose.rememberFlashcardState
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.Symbol
import com.niks0n.movieforevening.ui.theme.Coral
import com.niks0n.movieforevening.ui.theme.Ink
import com.niks0n.movieforevening.ui.theme.Lime

private val CardShape = RoundedCornerShape(32.dp)
// Rasterize the rounded corners together with the static poster before the card rotates.
private val FaceLayer = Modifier
    .fillMaxSize()
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .clip(CardShape)
private const val SwipeThreshold = .23f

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
    val card = rememberFlashcardState(movie.id, SwipeThreshold, onVote, onExit)
    val openDetails = { if (active && card.canTap) onDetails() }
    Flashcard(
        state = card,
        enabled = active,
        modifier = Modifier.fillMaxWidth().weight(1f).zIndex(1f),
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
                                translationX = card.offset.x
                                translationY = card.offset.y
                                rotationZ = 11 * card.displacement
                            } else {
                                val lifted = card.reveal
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
                        VoteFeedback { card.displacement }
                    } else {
                        // Dim an opaque card with a tint instead of alpha-blending an offscreen copy.
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.ModulateAlpha
                                    alpha = .42f * (1f - card.reveal)
                                }
                                .background(Ink, CardShape),
                        )
                    }
                }
            }
        }
    }
    VoteActions(onVote = { if (active) card.swipe(it) }, onDetails = openDetails)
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
                    alpha = (amount / SwipeThreshold).coerceIn(0f, 1f)
                }
                .background(color.copy(.18f), CardShape),
            contentAlignment = Alignment.Center,
        ) {
            Symbol(if (like) AppIcons.Heart else AppIcons.Cross, color)
        }
    }
}
