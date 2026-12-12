package com.niks0n.movieforevening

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
) {
    // Older entries in the saved list have no type and were always films.
    val kind get() = type ?: ContentType.MOVIE
    val episodic get() = isSeries || kind.episodic

    fun isValid(): Boolean = runCatching {
        id.length in 1..96 && title.isNotBlank() && title.length <= 256 &&
            (englishTitle == null || englishTitle.length <= 256) &&
            year in 1880..2100 && minutes in 1..1500 && genres.size <= 10 &&
            genres.all { it.length <= 64 } && description.length <= 4096 &&
            (poster == null || (poster.length < 2048 && poster.startsWith("https://"))) &&
            (rating == null || rating in 0.0..10.0) &&
            (imdbRating == null || imdbRating in 0.0..10.0) &&
            (ageRating == null || ageRating in 0..21) && (grossUsd == null || grossUsd >= 0)
    }.getOrDefault(false)
}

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

data class CatalogPage(val movies: List<Movie>, val next: String? = null)

fun interface MovieCatalog {
    suspend fun load(selection: Selection, cursor: String?): CatalogPage
}

internal class SampleCatalog(text: (Int) -> String) : MovieCatalog {
    // A fixed demo snapshot. Scores and worldwide grosses are rounded for offline use.
    val movies = listOf(
        Movie("sample:space", text(R.string.sample_space_title), 2014, 169,
            listOf(text(R.string.api_genre_scifi), text(R.string.api_genre_drama)),
            text(R.string.sample_space_description), art = "space",
            rating = 8.7, imdbRating = 8.7, ageRating = 12, grossUsd = 782_000_000L),
        Movie("sample:hotel", text(R.string.sample_hotel_title), 2014, 100,
            listOf(text(R.string.api_genre_comedy), text(R.string.api_genre_adventure)),
            text(R.string.sample_hotel_description), art = "hotel",
            rating = 8.0, imdbRating = 8.1, ageRating = 18, grossUsd = 174_000_000L),
        Movie("sample:jazz", text(R.string.sample_jazz_title), 2016, 128,
            listOf(text(R.string.api_genre_romance), text(R.string.api_genre_musical)),
            text(R.string.sample_jazz_description), art = "jazz",
            rating = 8.1, imdbRating = 8.0, ageRating = 16, grossUsd = 526_000_000L),
        Movie("sample:arrival", text(R.string.sample_arrival_title), 2016, 116,
            listOf(text(R.string.api_genre_scifi), text(R.string.api_genre_drama)),
            text(R.string.sample_arrival_description), art = "arrival",
            rating = 7.6, imdbRating = 7.9, ageRating = 16, grossUsd = 213_000_000L),
        Movie("sample:train", text(R.string.sample_train_title), 2017, 114,
            listOf(text(R.string.api_genre_mystery), text(R.string.api_genre_drama)),
            text(R.string.sample_train_description), art = "train",
            rating = 6.9, imdbRating = 6.5, ageRating = 18, grossUsd = 353_000_000L),
        Movie("sample:sea", text(R.string.sample_sea_title), 1966, 123,
            listOf(text(R.string.api_genre_comedy), text(R.string.api_genre_romance)),
            text(R.string.sample_sea_description), art = "heist",
            rating = 8.2, imdbRating = 7.5, ageRating = 12),
        Movie("sample:mars", text(R.string.sample_mars_title), 2015, 144,
            listOf(text(R.string.api_genre_scifi), text(R.string.api_genre_adventure)),
            text(R.string.sample_mars_description), art = "mars",
            rating = 7.8, imdbRating = 8.0, ageRating = 16, grossUsd = 630_000_000L),
        Movie("sample:sunrise", text(R.string.sample_sunrise_title), 1995, 101,
            listOf(text(R.string.api_genre_romance), text(R.string.api_genre_drama)),
            text(R.string.sample_sunrise_description), art = "sunrise",
            rating = 8.0, imdbRating = 8.1, ageRating = 18, grossUsd = 23_000_000L),
        Movie("sample:truman", text(R.string.sample_truman_title), 1998, 103,
            listOf(text(R.string.api_genre_comedy), text(R.string.api_genre_drama), text(R.string.api_genre_scifi)),
            text(R.string.sample_truman_description), art = "truman",
            rating = 8.3, imdbRating = 8.2, ageRating = 12, grossUsd = 264_000_000L),
        Movie("sample:moon", text(R.string.sample_moon_title), 2012, 94,
            listOf(text(R.string.api_genre_comedy), text(R.string.api_genre_adventure), text(R.string.api_genre_romance)),
            text(R.string.sample_moon_description), art = "moon",
            rating = 7.7, imdbRating = 7.8, ageRating = 12, grossUsd = 68_000_000L),
        Movie("sample:dream", text(R.string.sample_dream_title), 2010, 148,
            listOf(text(R.string.api_genre_scifi), text(R.string.api_genre_thriller)),
            text(R.string.sample_dream_description), art = "dream",
            rating = 8.7, imdbRating = 8.8, ageRating = 12, grossUsd = 864_000_000L),
        Movie("sample:island", text(R.string.sample_island_title), 2010, 138,
            listOf(text(R.string.api_genre_mystery), text(R.string.api_genre_thriller)),
            text(R.string.sample_island_description), art = "island",
            rating = 8.6, imdbRating = 8.2, ageRating = 18, grossUsd = 295_000_000L),
        Movie("sample:rope", text(R.string.sample_rope_title), 1948, 80,
            listOf(text(R.string.api_genre_thriller), text(R.string.api_genre_mystery)),
            text(R.string.sample_rope_description), art = "rope",
            rating = 7.8, imdbRating = 7.9),
        Movie("sample:gravity", text(R.string.sample_gravity_title), 2013, 91,
            listOf(text(R.string.api_genre_scifi), text(R.string.api_genre_thriller)),
            text(R.string.sample_gravity_description), art = "gravity",
            rating = 7.4, imdbRating = 7.7, ageRating = 12, grossUsd = 739_000_000L),
        Movie("sample:paris", text(R.string.sample_paris_title), 2011, 94,
            listOf(text(R.string.api_genre_comedy), text(R.string.api_genre_romance), text(R.string.api_genre_fantasy)),
            text(R.string.sample_paris_description), art = "paris",
            rating = 7.8, imdbRating = 7.6, ageRating = 18, grossUsd = 151_000_000L),
        Movie("sample:london", text(R.string.sample_london_title), 2010, 90,
            listOf(text(R.string.api_genre_mystery), text(R.string.api_genre_drama)),
            text(R.string.sample_london_description), art = "london",
            type = ContentType.SERIES, rating = 8.8, imdbRating = 9.0, ageRating = 16),
        Movie("sample:emotions", text(R.string.sample_emotions_title), 2024, 96,
            listOf(text(R.string.api_genre_comedy), text(R.string.api_genre_adventure)),
            text(R.string.sample_emotions_description), art = "emotions",
            type = ContentType.CARTOON, rating = 7.7, imdbRating = 7.5, ageRating = 6,
            grossUsd = 1_699_000_000L),
        Movie("sample:pines", text(R.string.sample_pines_title), 2012, 22,
            listOf(text(R.string.api_genre_comedy), text(R.string.api_genre_adventure), text(R.string.api_genre_mystery)),
            text(R.string.sample_pines_description), art = "pines",
            type = ContentType.ANIMATED_SERIES, rating = 8.9, imdbRating = 8.9, ageRating = 12),
        Movie("sample:spirits", text(R.string.sample_spirits_title), 2001, 125,
            listOf(text(R.string.api_genre_adventure), text(R.string.api_genre_fantasy)),
            text(R.string.sample_spirits_description), art = "spirits",
            type = ContentType.ANIME, rating = 8.6, imdbRating = 8.6, ageRating = 12,
            grossUsd = 361_000_000L),
        Movie("sample:journey", text(R.string.sample_journey_title), 2023, 24,
            listOf(text(R.string.api_genre_drama), text(R.string.api_genre_adventure), text(R.string.api_genre_fantasy)),
            text(R.string.sample_journey_description), art = "journey",
            type = ContentType.ANIME, isSeries = true, rating = 8.7, imdbRating = 8.9, ageRating = 16),
    )
    private val byId = movies.associateBy { it.id }

    // Re-resolve saved and shared demo cards on the viewing device.
    fun localized(movie: Movie): Movie = byId[movie.id] ?: movie

    override suspend fun load(selection: Selection, cursor: String?) = CatalogPage(movies.filter(selection::allows))
}
