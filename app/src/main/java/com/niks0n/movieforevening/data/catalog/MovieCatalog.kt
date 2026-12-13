package com.niks0n.movieforevening.data.catalog

import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.Selection

internal const val ONLINE_BATCH_SIZE = 40

data class CatalogPage(val movies: List<Movie>, val next: String? = null)

fun interface MovieCatalog {
    suspend fun load(selection: Selection, cursor: String?): CatalogPage
}
