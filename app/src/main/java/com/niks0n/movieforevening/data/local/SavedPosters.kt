package com.niks0n.movieforevening.data.local

import android.content.Context
import android.graphics.Bitmap
import coil3.ImageLoader
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import com.niks0n.movieforevening.data.network.thumbnailUrl
import com.niks0n.movieforevening.model.Movie
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.encodeUtf8

/** One durable image per URL, even when several saved titles share a poster. */
internal class SavedPosters(
    private val context: Context,
    folder: File? = null,
    private val imageLoader: () -> ImageLoader = { context.imageLoader },
) {
    private val directory by lazy { folder ?: File(context.noBackupFilesDir, "saved-posters") }
    // Reconcile and publish on one dispatcher. Network and bitmap work never block removal.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val slots = Semaphore(2)
    private val downloads = mutableMapOf<String, Job>()
    private var requested = emptySet<String>()
    private val available = MutableStateFlow<Map<String, File>>(emptyMap())
    val files = available.asStateFlow()

    fun sync(movies: List<Movie>, retryMissing: Boolean = false): Job = scope.launch {
        val urls = movies.mapNotNullTo(mutableSetOf(), Movie::poster)
        val removed = requested - urls
        val added = urls - requested
        requested = urls
        removed.forEach { downloads.remove(it)?.cancel() }

        val targets = urls.associateWith { fileFor(it) }
        val keep = targets.values.toSet()
        directory.listFiles()?.forEach { file ->
            if (file !in keep && file.isFile) file.delete()
        }
        if (removed.isNotEmpty()) clearCachedCopies(removed, urls)
        available.value = targets.filterValues { it.isFile && it.length() > 0 }

        for ((url, target) in targets) {
            if (url in available.value || url in downloads) continue
            if (!retryMissing && url !in added) continue
            downloads[url] = scope.launch download@{
                try {
                    val bytes = slots.withPermit {
                        withContext(Dispatchers.IO) { load(url) }
                    } ?: return@download
                    ensureActive()
                    writePoster(target, bytes)
                    available.value += url to target
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: IOException) {
                    // A missing image can be retried without losing the saved movie.
                } finally {
                    downloads.remove(url, coroutineContext[Job])
                }
            }
        }
    }

    private fun fileFor(url: String) = File(directory, url.encodeUtf8().sha256().hex() + ".jpg")

    internal suspend fun load(url: String, width: Int = 342, height: Int = 513): ByteArray? {
        val loader = imageLoader()
        val thumbnail = thumbnailUrl(url)
        fun cached(key: String) = loader.diskCache?.openSnapshot(key)?.use { true } == true
        val source = if (thumbnail != url && !cached(url) && cached(thumbnail)) thumbnail else url
        // Coil reuses the card from cache and delegates a miss to RetrofitPosterClient.
        val request = ImageRequest.Builder(context)
            .data(source)
            .size(width, height)
            .scale(Scale.FIT)
            .precision(Precision.EXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.READ_ONLY)
            .diskCachePolicy(CachePolicy.READ_ONLY)
            .build()
        val result = loader.execute(request) as? SuccessResult ?: return null
        val bytes = ByteArrayOutputStream()
        if (!result.image.toBitmap().compress(Bitmap.CompressFormat.JPEG, 90, bytes)) return null
        return bytes.toByteArray()
    }

    private fun writePoster(target: File, bytes: ByteArray) {
        directory.mkdirs()
        val temp = File(directory, target.name + ".part")
        try {
            temp.writeBytes(bytes)
            if (!temp.renameTo(target)) throw IOException("Could not save poster")
        } finally {
            temp.delete()
        }
    }

    private fun clearCachedCopies(removed: Set<String>, retained: Set<String>) {
        val loader = imageLoader()
        val remoteKeys = removed.flatMap { listOf(it, thumbnailUrl(it)) }.toSet() -
            retained.flatMap { listOf(it, thumbnailUrl(it)) }.toSet()
        val memoryKeys = remoteKeys + removed.map { fileFor(it).absolutePath }
        loader.memoryCache?.let { cache ->
            cache.keys.filter { it.key in memoryKeys }.forEach { cache.remove(it) }
        }
        for (key in remoteKeys) {
            try {
                loader.diskCache?.remove(key)
            } catch (_: IOException) {
                // A cache I/O error must not interrupt cleanup of the other posters.
            }
        }
    }
}
