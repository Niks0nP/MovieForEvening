package com.niks0n.movieforevening.ui.result

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.ScreenPreview
import com.niks0n.movieforevening.ui.artwork.Artwork
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.MovieDetails
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.components.behindDetails
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.facts
import com.niks0n.movieforevening.ui.theme.Paper
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.subheading

@Composable
internal fun ResultScreen(
    film: Movie,
    lastCard: Boolean,
    onContinue: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var detail by remember(film.id) { mutableStateOf(false) }

    BoxWithConstraints(modifier.behindDetails(detail)) {
        val compact = maxHeight < 670.dp
        val poster = minOf(maxWidth * .6f, ((maxHeight - 355.dp) * .68f).coerceIn(126.dp, 232.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopBar(
                label = stringResource(R.string.your_pick),
                back = onBack,
            )
            Spacer(Modifier.weight(1f))
            val shape = RoundedCornerShape(22.dp)

            Box(
                modifier = Modifier
                    .padding(top = 20.dp, bottom = 31.dp)
                    .width(poster)
                    .aspectRatio(.68f),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .rotate(-6f)
                        .background(appColors.secondaryContainer, shape),
                )
                Artwork(
                    movie = film,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .border(2.dp, Paper, shape)
                        .clickable(onClickLabel = stringResource(R.string.details)) { detail = true },
                )
                Icon(
                    imageVector = AppIcons.Heart,
                    contentDescription = null,
                    modifier = Modifier
                        .offset(y = 18.dp)
                        .size(44.dp)
                        .background(appColors.primaryContainer, CircleShape)
                        .padding(10.dp),
                    tint = appColors.onPrimaryContainer,
                )
            }
            Text(
                text = LocalMovieText.current.title(film),
                style = if (compact) subheading else MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = film.facts(),
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp),
            )
            Text(
                text = stringResource(R.string.saved_status),
                color = appColors.secondary,
                style = caption,
            )
            Spacer(Modifier.weight(1.3f))
            Spacer(Modifier.height(18.dp))
            PickActions(
                lastCard = lastCard,
                onContinue = onContinue,
                details = { detail = true },
                finish = onFinish,
            )
        }
    }
    if (detail) MovieDetails(film) { detail = false }
}

@Preview(locale = "ru")
@Composable
private fun ResultScreenPreview() {
    ScreenPreview(Page.RESULT) { frame ->
        ResultScreen(
            film = LocalMovieText.current.samples.movies.first(),
            lastCard = false,
            onContinue = {},
            onFinish = {},
            onBack = {},
            modifier = frame,
        )
    }
}
