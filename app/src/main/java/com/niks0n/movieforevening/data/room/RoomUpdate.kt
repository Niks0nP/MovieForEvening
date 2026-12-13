package com.niks0n.movieforevening.data.room

import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.MovieBatch

internal sealed interface RoomUpdate {
    data class Waiting(val invitation: Invitation) : RoomUpdate
    data class Started(val batch: MovieBatch, val demo: Boolean) : RoomUpdate
    data class Match(val movie: Movie) : RoomUpdate
    data object Complete : RoomUpdate
    data object PeerReady : RoomUpdate
    data object Loading : RoomUpdate
    data class Loaded(val batch: MovieBatch?) : RoomUpdate
    data class Failed(val issue: CatalogIssue, val status: Int? = null) : RoomUpdate
}
