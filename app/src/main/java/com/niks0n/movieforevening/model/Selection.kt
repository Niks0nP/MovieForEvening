package com.niks0n.movieforevening.model

data class Selection(
    val genres: Set<String> = emptySet(),
    val maxMinutes: Int = 240,
    val filters: MovieFilters = MovieFilters(),
) {
    fun toggleGenre(genre: String?) = copy(genres = when {
        genre == null -> emptySet()
        genre in genres -> genres - genre
        else -> genres + genre
    })

    val minMovieMinutes get() = if (maxMinutes < 65) 1 else 65

    fun allows(movie: Movie) = movie.minutes <= maxMinutes && filters.allows(movie) &&
        (movie.kind != ContentType.MOVIE || movie.minutes >= minMovieMinutes) &&
        (genres.isEmpty() || movie.genres.any { filmGenre -> genres.any { it.equals(filmGenre, ignoreCase = true) } })
}
