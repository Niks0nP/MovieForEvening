package com.niks0n.movieforevening.ui.artwork

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.data.network.thumbnailUrl
import com.niks0n.movieforevening.ui.theme.Ink
import com.niks0n.movieforevening.ui.theme.appColors
import java.io.File

// Only the saved list supplies this map. Missing posters are fetched by SavedPosters.
internal val LocalSavedPosters = compositionLocalOf<Map<String, File>?> { null }

@Composable
internal fun Artwork(
    movie: Movie,
    modifier: Modifier,
    thumbnail: Boolean = false,
    preview: Boolean = false,
) {
    val url = movie.poster
    val saved = LocalSavedPosters.current
    val file = saved?.get(url)
    var failed by remember(url, file) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(if (preview) Ink else appColors.outlineVariant),
    ) {
        if (url != null && (saved == null || file != null) && !failed) {
            val context = LocalContext.current
            val request = remember(context, url, file, thumbnail, preview) {
                // Reuse a full poster after voting instead of downloading a second copy for the recap.
                ImageRequest.Builder(context).apply {
                    if (file != null) {
                        data(file)
                        memoryCacheKey(file.absolutePath)
                    } else {
                        val useThumbnail = thumbnail && context.imageLoader.memoryCache?.get(MemoryCache.Key(url)) == null
                        data(if (useThumbnail) thumbnailUrl(url) else url)
                    }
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
                val image = if (LocalInspectionMode.current) {
                    // A static preview only draws the first frame.
                    remember(poster) { PosterCache.paint(poster) }
                } else {
                    produceState(PosterCache[poster]) {
                        if (value == null) value = PosterCache.render(poster)
                    }.value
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
