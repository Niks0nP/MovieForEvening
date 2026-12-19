package com.niks0n.movieforevening.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.artwork.Artwork
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.facts
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control

@Composable
internal fun FilmRow(
    movie: Movie,
    modifier: Modifier,
    open: () -> Unit,
    compact: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(appColors.surfaceContainer)
            .clickable(onClick = open)
            .padding(if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val poster = if (compact) Modifier.size(49.dp, 70.dp) else Modifier.size(66.dp, 94.dp)
        Artwork(
            movie = movie,
            modifier = poster.clip(RoundedCornerShape(12.dp)),
            thumbnail = true,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = LocalMovieText.current.title(movie),
                style = control,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = movie.facts(),
                color = appColors.onSurfaceVariant,
                style = caption.copy(fontSize = 13.sp),
            )
        }
        trailing()
    }
}
