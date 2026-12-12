package com.niks0n.movieforevening

import androidx.annotation.StringRes

enum class ContentType(val apiValue: String, @StringRes val label: Int, val episodic: Boolean = false) {
    MOVIE("movie", R.string.type_movie),
    SERIES("tv-series", R.string.type_series, true),
    CARTOON("cartoon", R.string.type_cartoon),
    ANIMATED_SERIES("animated-series", R.string.type_animated_series, true),
    ANIME("anime", R.string.type_anime);

    companion object {
        fun fromApi(value: String) = entries.firstOrNull { it.apiValue == value }
    }
}

data class MovieFilters(
    val contentType: ContentType? = ContentType.MOVIE,
    val minKp: Double? = 6.5,
    val minImdb: Double? = null,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val maxAge: Int? = null,
    val minGrossUsd: Long? = null,
) {
    val includesEpisodes get() = contentType == null || contentType.episodic || contentType == ContentType.ANIME

    fun yearError(currentYear: Int): Int? = when {
        yearFrom != null && yearFrom !in 1880..currentYear ||
            yearTo != null && yearTo !in 1880..currentYear -> R.string.year_out_of_range
        yearFrom != null && yearTo != null && yearFrom > yearTo ->
            R.string.year_reversed
        else -> null
    }

    fun allows(movie: Movie): Boolean =
        (contentType == null || contentType == movie.kind) &&
        (minKp == null || movie.rating != null && movie.rating >= minKp) &&
        (minImdb == null || movie.imdbRating != null && movie.imdbRating >= minImdb) &&
        (yearFrom == null || movie.year >= yearFrom) &&
        (yearTo == null || movie.year <= yearTo) &&
        (maxAge == null || movie.ageRating != null && movie.ageRating <= maxAge) &&
        (minGrossUsd == null || movie.grossUsd != null && movie.grossUsd >= minGrossUsd)
}
