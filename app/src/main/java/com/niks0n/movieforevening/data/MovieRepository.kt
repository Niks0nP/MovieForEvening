package com.niks0n.movieforevening.data

import com.niks0n.movieforevening.data.catalog.MovieCatalog
import com.niks0n.movieforevening.data.catalog.MoviePool
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.data.local.LocalStore
import com.niks0n.movieforevening.data.local.SavedDetails
import com.niks0n.movieforevening.data.local.SavedPosters
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.Selection

internal class MovieRepository(
    private val store: LocalStore,
    private val posters: SavedPosters,
    private val samples: SampleCatalog,
    val savedDetails: SavedDetails? = null,
    private val server: (Mood?) -> MovieCatalog,
) {
    var themeMode by store::themeMode

    var online: Boolean
        get() = store.online
        set(value) { store.online = value }

    val posterFiles = posters.files

    fun history(): List<Movie> = store.history().also {
        savedDetails?.sync(it)
        retryPosters(it)
    }

    fun retryPosters(history: List<Movie>) {
        posters.sync(history, retryMissing = true)
    }

    private fun saveHistory(history: List<Movie>, added: Movie? = null) {
        store.saveHistory(history)
        savedDetails?.sync(history, added)
        posters.sync(history)
    }

    fun savePick(movie: Movie, history: List<Movie>): List<Movie> =
        (listOf(movie) + history).distinctBy(Movie::id).also { saveHistory(it, movie) }

    fun forget(movieIds: Set<String>, history: List<Movie>): List<Movie> =
        history.filterNot { it.id in movieIds }.also(::saveHistory)

    fun newPool(selection: Selection, mood: Mood? = null): MoviePool {
        if (!online) return MoviePool(samples, selection)
        // The server resolves mood rules, including a stable surprise across all pages.
        val filters = if (mood == null) selection.forOnlineCatalog() else Selection()
        return MoviePool(server(mood), filters)
    }
}
