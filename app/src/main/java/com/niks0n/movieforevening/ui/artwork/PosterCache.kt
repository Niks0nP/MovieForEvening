package com.niks0n.movieforevening.ui.artwork

import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class PosterKey(val id: String, val art: String?, val thumbnail: Boolean)

/** Only generated artwork lives here. Coil manages downloaded images separately. */
internal object PosterCache {
    private val budget = minOf(Runtime.getRuntime().maxMemory() / 8, 16L * 1024 * 1024).toInt()
    private val cache = object : LruCache<PosterKey, ImageBitmap>(budget) {
        override fun sizeOf(key: PosterKey, value: ImageBitmap) = value.width * value.height * 4
    }

    operator fun get(key: PosterKey): ImageBitmap? = cache.get(key)

    suspend fun render(key: PosterKey): ImageBitmap = withContext(Dispatchers.Default) {
        cache.get(key) ?: paint(key).also { cache.put(key, it) }
    }

    private fun paint(key: PosterKey): ImageBitmap {
        val scale = if (key.thumbnail) .5f else 2f
        val image = ImageBitmap((400 * scale).toInt(), (580 * scale).toInt())
        CanvasDrawScope().draw(
            Density(1f), LayoutDirection.Ltr, Canvas(image), Size(image.width.toFloat(), image.height.toFloat()),
        ) {
            scale(scale, pivot = Offset.Zero) {
                val rng = Random(key.id.hashCode())
                when (key.art) {
                    "space", "gravity", "arrival", "mars" -> cosmos(key.art, rng)
                    "hotel" -> hotel()
                    else -> skyline(key.art, rng)
                }
                // Rasterize the grain once instead of replaying thousands of draw calls during a swipe.
                repeat(2100) {
                    drawCircle(Color.White.copy(alpha = rng.nextFloat() * .15f), rng.nextFloat() + .2f,
                        Offset(rng.nextFloat() * 400, rng.nextFloat() * 580))
                }
            }
        }
        image.prepareToDraw()
        return image
    }
}
