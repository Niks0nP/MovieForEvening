package com.niks0n.movieforevening.ui.artwork

import com.niks0n.movieforevening.data.network.thumbnailUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class ArtworkTest {
    @Test fun onlyResizeStandardTmdbPosters() {
        val url = "https://image.tmdb.org/t/p/w500/movie.jpg"
        val thumbnail = "https://image.tmdb.org/t/p/w185/movie.jpg"
        assertEquals(thumbnail, thumbnailUrl(url))
        assertEquals(thumbnail, thumbnailUrl(thumbnail))
        val external = "https://example.org/t/p/w500/movie.jpg"
        assertEquals(external, thumbnailUrl(external))
    }
}
