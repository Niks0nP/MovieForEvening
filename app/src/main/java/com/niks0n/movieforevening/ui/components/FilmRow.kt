package com.niks0n.movieforevening.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
    onClick: () -> Unit,
    selected: Boolean? = null,
    compact: Boolean = false,
    imdbOnly: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    val interaction = if (selected == null) {
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(appColors.surfaceContainer)
            .clickable(onClick = onClick)
    } else {
        Modifier
            .selectionSurface(selected)
            .toggleable(value = selected, role = Role.Checkbox) { onClick() }
    }
    // The full-size bookmark includes its own horizontal padding.
    val padding = if (compact) PaddingValues(8.dp) else {
        PaddingValues(start = 10.dp, top = 10.dp, end = 2.dp, bottom = 10.dp)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(interaction)
            .padding(padding),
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
                .padding(start = 12.dp, end = if (compact) 12.dp else 0.dp),
        ) {
            Text(
                text = LocalMovieText.current.title(movie),
                color = if (selected == true) appColors.primary else appColors.onSurface,
                style = control,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = movie.facts(imdbOnly = imdbOnly),
                color = appColors.onSurfaceVariant,
                style = caption.copy(fontSize = 13.sp),
            )
        }
        if (selected == null) {
            trailing()
        } else {
            // Reserve the same space as the bookmark so titles do not reflow.
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                SelectionIndicator(selected)
            }
        }
    }
}
