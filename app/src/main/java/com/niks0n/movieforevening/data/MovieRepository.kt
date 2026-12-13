package com.niks0n.movieforevening.data

import com.niks0n.movieforevening.data.catalog.CatalogError
import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.data.catalog.MoviePool
import com.niks0n.movieforevening.data.catalog.PoiskKinoCatalog
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.data.local.LocalStore
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.Selection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class MovieRepository(
    private val store: LocalStore,
    private val samples: SampleCatalog,
) {
    val configured get() = store.configured

    fun configure(token: String) = store.configure(token.trim())

    fun history(): List<Movie> = store.history()

    fun savePick(movie: Movie, history: List<Movie>): List<Movie> =
        (listOf(movie) + history).distinctBy(Movie::id).take(50).also(store::saveHistory)

    fun forget(movie: Movie, history: List<Movie>): List<Movie> =
        history.filterNot { it.id == movie.id }.also(store::saveHistory)

    suspend fun newPool(selection: Selection): MoviePool = withContext(Dispatchers.IO) {
        val token = try {
            store.catalogKey()
        } catch (_: IllegalStateException) {
            throw CatalogError(CatalogIssue.REENTER_KEY)
        }
        val catalog = if (token == null) samples else PoiskKinoCatalog(token)
        MoviePool(catalog, selection)
    }
}
