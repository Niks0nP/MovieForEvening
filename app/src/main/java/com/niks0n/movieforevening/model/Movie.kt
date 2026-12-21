package com.niks0n.movieforevening.model

import androidx.annotation.Keep

@Keep
data class Movie(
    val id: String,
    val title: String,
    val year: Int,
    val minutes: Int,
    val genres: List<String>,
    val description: String,
    val poster: String? = null,
    val rating: Double? = null,
    val art: String? = null,
    val imdbRating: Double? = null,
    val ageRating: Int? = null,
    val type: ContentType? = null,
    val isSeries: Boolean = false,
    val grossUsd: Long? = null,
    val englishTitle: String? = null,
    val productionRegions: Set<ProductionRegion>? = null,
    val testData: Boolean = false,
    val series: SeriesInfo? = null,
) {
    // Older entries in the saved list have no type and were always films.
    val kind get() = if (type == ContentType.ANIME && isSeries) ContentType.ANIME_SERIES
        else type ?: ContentType.MOVIE
    val episodic get() = isSeries || kind.episodic

    fun isValid(): Boolean = runCatching {
        id.length in 1..96 && title.isNotBlank() && title.length <= 256 &&
            (englishTitle == null || englishTitle.length <= 256) &&
            year in 1880..2100 && minutes in 1..1500 && genres.size <= 10 &&
            genres.all { it.length <= 64 } && description.length <= 4096 &&
            (poster == null || (poster.length < 2048 && poster.startsWith("https://"))) &&
            (rating == null || rating in 0.0..10.0) &&
            (imdbRating == null || imdbRating in 0.0..10.0) &&
            (ageRating == null || ageRating in 0..21) && (grossUsd == null || grossUsd >= 0) &&
            (series == null || episodic && series.isValid(year))
    }.getOrDefault(false)
}

@Keep
enum class SeriesStatus { ONGOING, ENDED, CANCELED }

@Keep
data class SeriesInfo(
    val seasons: Int,
    val episodes: Int,
    val status: SeriesStatus,
    val endYear: Int? = null,
    val miniSeries: Boolean = false,
    val estimatedRuntime: Boolean = false,
) {
    fun isValid(start: Int) = seasons > 0 && episodes > 0 && status in SeriesStatus.entries &&
        (endYear == null || status != SeriesStatus.ONGOING && endYear in start..2100)
}
