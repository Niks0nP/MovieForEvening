package com.niks0n.movieforevening.model

enum class ContentType(val apiValue: String, val episodic: Boolean = false) {
    MOVIE("movie"),
    SERIES("tv-series", true),
    CARTOON("cartoon"),
    ANIMATED_SERIES("animated-series", true),
    ANIME("anime"),
    ANIME_SERIES("anime-series", true);

    companion object {
        fun fromApi(value: String) = entries.firstOrNull { it.apiValue == value }
    }
}
