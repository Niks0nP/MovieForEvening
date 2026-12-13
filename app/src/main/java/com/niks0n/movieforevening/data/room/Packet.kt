package com.niks0n.movieforevening.data.room

import com.niks0n.movieforevening.data.catalog.ONLINE_BATCH_SIZE
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.MovieBatch

internal class Packet(
    val kind: String,
    val id: String? = null,
    val movies: List<Movie>? = null,
    val demo: Boolean = false,
    val hasMore: Boolean = false,
    val status: Int? = null,
) {
    fun batch(): MovieBatch {
        if (kind != "deck" || movies == null || movies.size !in 1..ONLINE_BATCH_SIZE ||
            !movies.all(Movie::isValid) || movies.distinctBy { it.id }.size != movies.size
        ) throw RoomError(RoomIssue.DECK)
        return MovieBatch(movies, hasMore)
    }

    companion object {
        fun deck(batch: MovieBatch, demo: Boolean) =
            Packet("deck", movies = batch.movies, demo = demo, hasMore = batch.hasMore)
    }
}
