package com.niks0n.movieforevening.data.local

import android.content.Context
import com.google.gson.Gson
import com.niks0n.movieforevening.data.network.MovieNetwork
import com.niks0n.movieforevening.data.network.thumbnailUrl
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.TitleDetails
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.encodeUtf8

/** The normal saved list and LAN messages stay small. Each bookmark owns its extra files. */
internal class SavedDetails(
    private val context: Context,
    private val posters: SavedPosters,
    folder: File? = null,
    private val fetch: suspend (String, String) -> TitleDetails? = { id, language ->
        MovieNetwork.shared.catalog.details(id, language).forId(id)
    },
) {
    private val root by lazy { folder ?: File(context.noBackupFilesDir, "saved-details") }
    private val gson by lazy { Gson() }
    private val serial = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + serial)
    private val slots = Semaphore(3)
    private val locks = Array(64) { Mutex() }
    private var saved = emptySet<String>()

    fun sync(history: List<Movie>, added: Movie? = null) = scope.launch {
        val ids = history.mapNotNullTo(mutableSetOf()) { it.id.takeIf(CatalogId::matches) }
        saved = ids
        val keep = ids.mapTo(mutableSetOf()) { it.replace(':', '-') }
        root.listFiles()?.forEach { dir ->
            if (dir.name !in keep && dir.isDirectory) {
                dir.listFiles()?.forEach { it.delete() }
                dir.delete()
            }
        }
        // Old bookmarks are upgraded on first open, without fetching the entire library at startup.
        if (added != null && added.id in ids) {
            val language = context.resources.configuration.locales[0].language
            val details = readOrFetch(added.id, language) ?: return@launch
            saveImages(details)
        }
    }

    suspend fun load(id: String, language: String): TitleDetails? {
        val details = readOrFetch(id, language) ?: return null
        // Continue after the sheet closes, including people outside the visible part of the row.
        scope.launch { saveImages(details) }
        return details
    }

    private fun CoroutineScope.saveImages(details: TitleDetails) {
        val id = details.movie.id
        if (id !in saved) return
        val info = details.info
        val people = info.directors + info.creators + info.cast
        val photos = listOfNotNull(info.backdrop) + people.mapNotNull { it.photo }
        for (url in photos.distinct()) launch { image(id, url) }
    }

    private suspend fun readOrFetch(id: String, language: String): TitleDetails? = withContext(serial) {
        if (!CatalogId.matches(id)) return@withContext null
        val lang = if (language == "ru") "ru" else "en"
        val file = File(folder(id), "$lang.json")
        guard(file) {
            val cached = read(file, id)
            if (cached != null) return@guard cached
            val fresh = slots.withPermit { fetch(id, lang) }?.takeIf { it.movie.id == id } ?: return@guard null
            if (id in saved) write(file, gson.toJson(fresh).toByteArray())
            fresh
        } ?: read(File(folder(id), if (lang == "ru") "en.json" else "ru.json"), id)
    }

    // Only allow known CDN paths. Related movies opened for preview are not silently bookmarked.
    suspend fun image(id: String, url: String): Any? = withContext(serial) {
        if (!CatalogId.matches(id) || !ImageUrl.matches(url)) return@withContext null
        val source = thumbnailUrl(url)
        if (id !in saved) return@withContext source
        val file = File(folder(id), source.encodeUtf8().sha256().hex() + ".jpg")
        guard(file) {
            if (file.isFile && file.length() > 0) return@guard file
            val bytes = slots.withPermit {
                if (id !in saved) return@withPermit null
                withContext(Dispatchers.IO) {
                    if (source.contains("/w780/")) posters.load(source, 780, 439)
                    else posters.load(source, 185, 278)
                }
            } ?: return@guard null
            if (id !in saved) return@guard null
            if (write(file, bytes)) file else bytes
        }
    }

    private fun folder(id: String) = File(root, id.replace(':', '-'))

    private fun read(file: File, id: String): TitleDetails? {
        if (!file.isFile) return null
        return runCatching {
            gson.fromJson(file.readText(), TitleDetails::class.java)
                .takeIf { it.movie.id == id && it.movie.isValid() }
        }.getOrNull()
    }

    private fun write(file: File, bytes: ByteArray): Boolean {
        val temp = File(file.parentFile, file.name + ".part")
        return try {
            file.parentFile?.mkdirs()
            temp.writeBytes(bytes)
            temp.renameTo(file)
        } catch (_: IOException) {
            false
        } finally {
            temp.delete()
        }
    }

    // A user may open the sheet while its background download is still running.
    private suspend fun <T> guard(file: File, block: suspend () -> T?): T? = try {
        locks[Math.floorMod(file.hashCode(), locks.size)].withLock { block() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private companion object {
        val CatalogId = Regex("tmdb:(?:tv:)?[1-9][0-9]{0,9}")
        val ImageUrl = Regex("https://image\\.tmdb\\.org/t/p/w(?:185|500|780)/[A-Za-z0-9_.-]+")
    }
}
