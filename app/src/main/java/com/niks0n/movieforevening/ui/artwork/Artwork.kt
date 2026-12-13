package com.niks0n.movieforevening.ui.artwork

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.niks0n.movieforevening.model.Movie
import kotlin.math.max
import kotlin.random.Random

@Composable
internal fun Artwork(movie: Movie, modifier: Modifier) {
    Box(modifier.clipToBounds()) {
        Canvas(Modifier.fillMaxSize()) {
            val scale = max(size.width / 400, size.height / 580)
            withTransform({
                translate((size.width - 400 * scale) / 2, (size.height - 580 * scale) / 2)
                scale(scale, scale, Offset.Zero)
            }) {
                val rng = Random(movie.id.hashCode())
                when (movie.art) {
                    "space", "gravity", "arrival", "mars" -> cosmos(movie.art, rng)
                    "hotel" -> hotel()
                    else -> skyline(movie.art, rng)
                }
                // Grain softens the flat fills of the miniature screen prints.
                repeat(2100) {
                    drawCircle(Color.White.copy(alpha = rng.nextFloat() * .15f), rng.nextFloat() + .2f,
                        Offset(rng.nextFloat() * 400, rng.nextFloat() * 580))
                }
            }
        }
        if (movie.poster != null) {
            AsyncImage(model = movie.poster, contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
        }
    }
}
