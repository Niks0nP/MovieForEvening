package com.niks0n.movieforevening.model

enum class YearError { OUT_OF_RANGE, REVERSED }

data class MovieFilters(
    val contentType: ContentType? = ContentType.MOVIE,
    val minKp: Double? = null,
    val minImdb: Double? = null,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val maxAge: Int? = null,
    val minGrossUsd: Long? = null,
    val regions: Set<ProductionRegion> = emptySet(),
    val completedOnly: Boolean = false,
    val miniSeriesOnly: Boolean = false,
) {
    fun toggleRegion(region: ProductionRegion?) = copy(regions = when {
        region == null -> emptySet()
        region in regions -> regions - region
        else -> regions + region
    })

    val includesEpisodes get() = contentType == null || contentType.episodic
    val seriesOnly get() = contentType?.episodic == true || completedOnly || miniSeriesOnly

    fun selectType(type: ContentType?): MovieFilters {
        val episodesAllowed = type == null || type.episodic
        return copy(
            contentType = type,
            completedOnly = episodesAllowed && completedOnly,
            miniSeriesOnly = episodesAllowed && miniSeriesOnly,
            minGrossUsd = if (type?.episodic == true) null else minGrossUsd,
        )
    }

    fun yearError(currentYear: Int): YearError? = when {
        yearFrom != null && yearFrom !in 1880..currentYear ||
            yearTo != null && yearTo !in 1880..currentYear -> YearError.OUT_OF_RANGE
        yearFrom != null && yearTo != null && yearFrom > yearTo ->
            YearError.REVERSED
        else -> null
    }

    fun allows(movie: Movie): Boolean =
        (contentType == null || contentType == movie.kind) &&
        (!completedOnly || movie.series?.status == SeriesStatus.ENDED) &&
        (!miniSeriesOnly || movie.series?.miniSeries == true) &&
        (regions.isEmpty() || movie.productionRegions?.any { it in regions } == true) &&
        (minKp == null || movie.rating != null && movie.rating >= minKp) &&
        (minImdb == null || movie.imdbRating != null && movie.imdbRating >= minImdb) &&
        (yearFrom == null || movie.year >= yearFrom) &&
        (yearTo == null || movie.year <= yearTo) &&
        (maxAge == null || movie.ageRating != null && movie.ageRating <= maxAge) &&
        (minGrossUsd == null || movie.grossUsd != null && movie.grossUsd >= minGrossUsd)

    companion object {
        fun defaults(online: Boolean) = if (online) MovieFilters() else MovieFilters(minKp = 6.5)
    }
}
