package com.niks0n.movieforevening.data.room

import com.niks0n.movieforevening.model.Movie

// A single owner serializes the two streams of votes, including simultaneous likes.
internal class Round(movies: List<Movie>) {
    private val byId = movies.associateBy { it.id }
    private val likes = List(2) { mutableSetOf<String>() }
    private val finished = mutableSetOf<Int>()
    val isOver get() = finished.size == 2

    fun vote(player: Int, id: String?): Movie? {
        if (player in finished) return null
        if (id == null) {
            finished += player
        } else if (id in byId && likes[player].add(id) && id in likes[1 - player]) {
            return byId[id]
        }
        return null
    }
}
