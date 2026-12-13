package com.niks0n.movieforevening.ui.artwork

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.theme.Raised

@Composable
internal fun Artwork(movie: Movie, modifier: Modifier, thumbnail: Boolean = false) {
    val url = movie.poster
    var failed by remember(url) { mutableStateOf(false) }
    Box(modifier.background(Raised)) {
        if (url != null && !failed) {
            // Coil sizes the request to this slot. Don't draw a second poster behind it.
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true },
            )
        } else {
            val poster = remember(movie.id, movie.art, thumbnail) { PosterKey(movie.id, movie.art, thumbnail) }
            key(poster) {
                val image by produceState(PosterCache[poster]) {
                    if (value == null) value = PosterCache.render(poster)
                }
                image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
        }
    }
}
