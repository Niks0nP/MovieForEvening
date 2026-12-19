package com.niks0n.movieforevening.ui.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.artwork.Artwork
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.facts
import com.niks0n.movieforevening.ui.text.genreNames
import com.niks0n.movieforevening.ui.text.label
import com.niks0n.movieforevening.ui.text.scores
import com.niks0n.movieforevening.ui.text.statusText
import com.niks0n.movieforevening.ui.theme.Ink
import com.niks0n.movieforevening.ui.theme.Lilac
import com.niks0n.movieforevening.ui.theme.Lime
import com.niks0n.movieforevening.ui.theme.Paper
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline

@Composable
internal fun FilmFace(
    movie: Movie,
    demo: Boolean,
    modifier: Modifier,
) {
    Box(modifier) {
        Artwork(
            movie = movie,
            modifier = Modifier.fillMaxSize(),
            preview = true,
        )
        Row(
            modifier = Modifier
                .padding(16.dp)
                .padding(end = if (movie.ageRating == null) 0.dp else 58.dp)
                .background(Ink.copy(.74f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.MovieFilter,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Lime,
            )
            Spacer(Modifier.width(6.dp))
            val source = stringResource(when {
                demo -> R.string.demo
                movie.testData -> R.string.server_test
                else -> R.string.catalog_provider
            })
            val label = when {
                movie.episodic -> stringResource(movie.kind.label)
                movie.kind == ContentType.MOVIE -> source
                else -> stringResource(R.string.card_source, source, stringResource(movie.kind.label))
            }
            Text(
                text = label,
                color = Paper,
                style = caption.copy(fontWeight = FontWeight.Bold),
            )
        }
        movie.ageRating?.let { age ->
            Text(
                text = stringResource(R.string.age_value, age),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Ink.copy(.74f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                color = Paper,
                style = caption.copy(fontWeight = FontWeight.ExtraBold),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(
                    0f to Color.Transparent, .35f to Color(0x960B0910), 1f to Color(0xFB0D0B13)
                ))
                .padding(start = 20.dp, end = 20.dp, top = 72.dp, bottom = 20.dp),
        ) {
            Text(
                text = movie.genreNames(2),
                color = Lime,
                style = control.copy(fontSize = 15.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = LocalMovieText.current.title(movie),
                style = headline.copy(fontSize = 32.sp, lineHeight = 34.sp),
                color = Paper,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = movie.facts(withRating = false),
                style = caption.copy(fontSize = 15.sp),
                color = Paper.copy(.9f),
            )
            movie.series?.let { info ->
                Spacer(Modifier.height(5.dp))
                Text(
                    text = stringResource(R.string.series_compact, info.seasons, info.episodes, info.statusText()),
                    style = caption,
                    color = Paper.copy(.9f),
                )
            }
            val scores = movie.scores()
            if (scores.isNotEmpty()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = scores,
                    style = caption.copy(fontWeight = FontWeight.ExtraBold),
                    color = Lilac,
                )
            }
        }
    }
}
