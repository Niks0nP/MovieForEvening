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
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.theme.Ink
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
internal fun Artwork(
    movie: Movie,
    modifier: Modifier,
    thumbnail: Boolean = false,
    preview: Boolean = false,
) {
    val url = movie.poster
    var failed by remember(url) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(if (preview) Ink else appColors.outlineVariant),
    ) {
        if (url != null && !failed) {
            val context = LocalContext.current
            val request = remember(context, url, thumbnail, preview) {
                // Reuse a full poster after voting instead of downloading a second copy for the recap.
                val data = if (thumbnail && context.imageLoader.memoryCache?.get(MemoryCache.Key(url)) == null)
                    thumbnailUrl(url) else url
                ImageRequest.Builder(context).data(data).apply {
                    if (preview) diskCachePolicy(CachePolicy.READ_ONLY)
                }.build()
            }
            AsyncImage(
                model = request,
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
                image?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
    }
}

private const val FullPoster = "https://image.tmdb.org/t/p/w500/"

internal fun thumbnailUrl(url: String): String =
    if (url.startsWith(FullPoster)) "https://image.tmdb.org/t/p/w185/" + url.removePrefix(FullPoster)
    else url
