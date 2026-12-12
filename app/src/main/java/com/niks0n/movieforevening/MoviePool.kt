package com.niks0n.movieforevening

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal const val ONLINE_BATCH_SIZE = 40
internal data class MovieBatch(val movies: List<Movie>, val hasMore: Boolean)

/** One pool per evening. Only the host (or a solo player) talks to the catalog. */
internal class MoviePool(private val catalog: MovieCatalog, private val selection: Selection) {
    val demo = catalog === SampleCatalog
    private val batchSize = if (demo) 5 else ONLINE_BATCH_SIZE
    private val seen = mutableSetOf<String>()
    private val requested = mutableSetOf<String?>()
    private var cursor: String? = null
    private var remaining = emptyList<Movie>()

    suspend fun nextBatch(): MovieBatch? {
        // A page may contain only duplicates or movies discarded by the local filters.
        while (remaining.isEmpty() && cursor !in requested) {
            currentCoroutineContext().ensureActive()
            val page = try {
                catalog.load(selection, cursor)
            } catch (e: CancellationException) {
                throw e
            } catch (e: CatalogError) {
                throw e
            } catch (_: Exception) {
                throw CatalogError("ПоискКино недоступен. Проверьте подключение к интернету.")
            }
            // Advance only after a successful response so a retry uses the same cursor.
            requested += cursor
            cursor = page.next
            remaining = page.movies.filter { selection.allows(it) && seen.add(it.id) }.shuffled()
        }
        if (remaining.isEmpty()) return null
        val movies = remaining.take(batchSize)
        remaining = remaining.drop(movies.size)
        return MovieBatch(movies, remaining.isNotEmpty() || cursor !in requested)
    }
}
