package com.niks0n.movieforevening.model

data class Selection(
    val genres: Set<String> = emptySet(),
    val maxMinutes: Int = 240,
    val filters: MovieFilters = MovieFilters(),
    val excludedGenres: Set<String> = emptySet(),
) {
    fun toggleGenre(genre: String?) = copy(genres = when {
        genre == null -> emptySet()
        genre in genres -> genres - genre
        else -> genres + genre
    })

    val minMovieMinutes get() = if (maxMinutes < 65) 1 else 65

    // Keep shared choices when switching sources, without carrying demo-only constraints online.
    fun forOnlineCatalog() = copy(
        filters = filters.copy(
            minKp = null,
            contentType = if (filters.contentType?.episodic == true) ContentType.MOVIE else filters.contentType,
        ),
        maxMinutes = if (filters.contentType?.episodic == true && maxMinutes < 65) 240 else maxMinutes,
    )

    fun allows(movie: Movie) = movie.minutes <= maxMinutes && filters.allows(movie) &&
        (movie.kind != ContentType.MOVIE || movie.minutes >= minMovieMinutes) &&
        (genres.isEmpty() || movie.hasAnyGenre(genres)) &&
        (excludedGenres.isEmpty() || !movie.hasAnyGenre(excludedGenres))

    private fun Movie.hasAnyGenre(names: Set<String>) =
        genres.any { genre -> names.any { it.equals(genre, ignoreCase = true) } }
}
