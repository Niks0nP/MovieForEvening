package com.niks0n.movieforevening.ui.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.ScreenPreview
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.CinemaDuo
import com.niks0n.movieforevening.ui.components.FilmRow
import com.niks0n.movieforevening.ui.components.MovieDetails
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.components.behindDetails
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.UserMessage
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.lilacTint
import com.niks0n.movieforevening.ui.theme.subheading

@Composable
internal fun RecapScreen(
    picks: List<Movie>,
    reviewed: Int,
    nextBatch: NextBatch,
    error: UserMessage?,
    solo: Boolean,
    demo: Boolean,
    onMore: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by remember { mutableStateOf<Movie?>(null) }
    val ended = nextBatch == NextBatch.ENDED

    BoxWithConstraints(
        modifier = modifier.behindDetails(selected != null),
    ) {
        val short = maxHeight < 540.dp
        val compact = maxHeight < 650.dp

        Column(
            modifier = if (short) Modifier
                .verticalScroll(rememberScrollState())
                .height(640.dp) else Modifier.fillMaxSize(),
        ) {
            TopBar(
                label = stringResource(R.string.evening_recap),
                back = onBack,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (compact) 4.dp else 10.dp)
                    .background(appColors.primaryContainer, RoundedCornerShape(24.dp))
                    .padding(if (compact) 12.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .background(appColors.onPrimaryContainer, CircleShape)
                        .padding(10.dp),
                    tint = appColors.primaryContainer,
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = stringResource(if (ended) R.string.session_finished else R.string.deck_finished),
                        style = subheading.copy(fontSize = 19.sp),
                        color = appColors.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.reviewed_count, reviewed),
                        style = caption,
                        color = appColors.onPrimaryContainer.copy(.72f),
                    )
                }
            }
            if (picks.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CinemaDuo(Modifier.height(112.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(if (solo) R.string.no_picks else R.string.no_matches),
                        style = subheading,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (compact) 6.dp else 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(if (solo) R.string.your_picks else R.string.matches),
                        style = subheading,
                    )
                    Text(
                        text = picks.size.toString(),
                        modifier = Modifier
                            .padding(start = 9.dp)
                            .background(appColors.lilacTint, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        fontWeight = FontWeight.ExtraBold,
                        color = appColors.secondary,
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(picks.asReversed(), key = Movie::id) { movie ->
                        FilmRow(
                            movie = movie,
                            modifier = Modifier,
                            onClick = { selected = movie },
                            compact = true,
                        ) {
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = appColors.secondary,
                            )
                        }
                    }
                }
            }
            RecapActions(
                state = nextBatch,
                error = error,
                solo = solo,
                demo = demo,
                onMore = onMore,
                onFinish = onFinish,
            )
        }
    }
    selected?.let { MovieDetails(it) { selected = null } }
}

@Preview(locale = "ru")
@Composable
private fun RecapScreenPreview() {
    ScreenPreview(Page.RECAP) { frame ->
        RecapScreen(
            picks = LocalMovieText.current.samples.movies.take(2),
            reviewed = 5,
            nextBatch = NextBatch.AVAILABLE,
            error = null,
            solo = false,
            demo = true,
            onMore = {},
            onFinish = {},
            onBack = {},
            modifier = frame,
        )
    }
}
