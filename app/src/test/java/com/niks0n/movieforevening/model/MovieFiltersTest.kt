package com.niks0n.movieforevening.model

import com.google.gson.Gson
import com.niks0n.movieforevening.data.catalog.CloudflareResponse
import com.niks0n.movieforevening.data.room.Packet
import com.niks0n.movieforevening.testing.serverCatalog
import com.niks0n.movieforevening.testing.testCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MovieFiltersTest {
    private val movie = testCatalog.movies.first().copy(
        year = 2014, rating = 7.5, imdbRating = 8.0, ageRating = 12, grossUsd = 500_000_000L
    )
    private val filters = MovieFilters(
        minKp = 7.5, minImdb = 8.0, yearFrom = 2014, yearTo = 2016, maxAge = 12, minGrossUsd = 500_000_000L
    )

    @Test fun allConditionsMustHoldAndBoundsAreInclusive() {
        assertTrue(filters.allows(movie))
        assertTrue(filters.allows(movie.copy(year = 2016, ageRating = 0)))
        val excluded = listOf(
            movie.copy(year = 2013), movie.copy(year = 2017), movie.copy(rating = 7.49),
            movie.copy(imdbRating = 7.99), movie.copy(ageRating = 16),
            movie.copy(grossUsd = 499_999_999L), movie.copy(type = ContentType.CARTOON),
            movie.copy(grossUsd = null), movie.copy(rating = null),
            movie.copy(imdbRating = null), movie.copy(ageRating = null)
        )
        assertFalse(excluded.any(filters::allows))
        assertTrue(excluded.all(MovieFilters(contentType = null, minKp = null)::allows))
    }

    @Test fun queryCombinesGenreDurationAndAllNewFiltersOnEveryPage() {
        val selection = Selection(setOf("Драма", "Фантастика"), 150, filters)
        val query = serverCatalog.request(selection, null)
        assertEquals("movie", query["contentType"].asString)
        assertEquals(listOf("drama", "sci-fi"), query.getAsJsonArray("genres").map { it.asString })
        assertFalse(query.has("minKp"))
        assertEquals(8.0, query["minImdb"].asDouble, 0.001)
        assertEquals(2014, query["yearFrom"].asInt)
        assertEquals(2016, query["yearTo"].asInt)
        assertEquals(12, query["maxAge"].asInt)
        assertEquals(500_000_000L, query["minGrossUsd"].asLong)
        assertEquals(65, query["minMinutes"].asInt)
        assertEquals(150, query["maxMinutes"].asInt)
        query.addProperty("cursor", "second")
        assertEquals(query, serverCatalog.request(selection, "second"))
    }

    @Test fun disabledFiltersAreOmittedAndZeroPlusIsNotUnrestricted() {
        val any = MovieFilters(contentType = null, minKp = null)
        val query = serverCatalog.request(Selection(filters = any), null)
        assertEquals(setOf("language", "limit", "minMinutes", "maxMinutes", "includeSeries"), query.keySet())
        val zero = any.copy(maxAge = 0, yearFrom = 2014, yearTo = 2014)
        val exact = serverCatalog.request(Selection(filters = zero), null)
        assertEquals(0, exact["maxAge"].asInt)
        assertEquals(2014, exact["yearFrom"].asInt)
        assertEquals(2014, exact["yearTo"].asInt)
        assertTrue(zero.allows(movie.copy(ageRating = 0)))
        assertFalse(zero.allows(movie))
        assertFalse(zero.allows(movie.copy(ageRating = null)))
    }

    @Test fun yearsCanBeOpenEndedButNotReversedOrOutsideRange() {
        assertNull(filters.copy(yearFrom = null).yearError(2026))
        assertNull(filters.copy(yearTo = null).yearError(2026))
        assertNotNull(filters.copy(yearTo = 2010).yearError(2026))
        assertNotNull(filters.copy(yearTo = 2027).yearError(2026))
        assertNotNull(filters.copy(yearFrom = 188).yearError(2026))
        val query = serverCatalog.request(Selection(filters = filters.copy(yearFrom = null)), null)
        assertFalse(query.has("yearFrom"))
        assertEquals(2016, query["yearTo"].asInt)
    }

    @Test fun switchingOnlineClearsUnsupportedFiltersAndPreservesCompatibleOnes() {
        val series = Selection(setOf("Комедия"), 30, filters.copy(contentType = ContentType.ANIMATED_SERIES))
        val online = series.forOnlineCatalog()
        assertEquals(series.genres, online.genres)
        assertEquals(30, online.maxMinutes)
        assertEquals(series.filters.copy(minKp = null), online.filters)
        assertTrue(MovieFilters.defaults(true).allows(movie.copy(rating = null)))
        assertFalse(MovieFilters.defaults(false).allows(movie.copy(rating = null)))
        val demo = Selection(maxMinutes = 30, filters = MovieFilters(contentType = ContentType.ANIMATED_SERIES))
        val episode = testCatalog.movies.first { it.kind == ContentType.ANIMATED_SERIES }
        assertTrue(episode.episodic && demo.allows(episode))
        assertFalse(demo.allows(episode.copy(minutes = 31)))
        assertFalse(Selection().allows(episode))
    }

    @Test fun ratingsFeesAndTypesSurviveJsonAndOldSavedFilmsRemainValid() {
        val doc = """{"title":"Кино","type":"cartoon","minutes":94,"year":2024,"ageRating":6,"imdbRating":8.3"""
        val json = """{"demo":true,"movies":[$doc,"id":"demo:1","grossUsd":3200000000},$doc,"id":"demo:2"}]}"""
        val films = CloudflareResponse.parse(json.reader()).movies
        assertTrue(films.all { it.testData && it.rating == null })
        val film = films.first()
        assertEquals(ContentType.CARTOON, film.kind)
        assertEquals(6, film.ageRating)
        assertEquals(8.3, film.imdbRating!!, .0001)
        assertEquals(3_200_000_000L, film.grossUsd)
        assertEquals(listOf(film), films.filter(MovieFilters(contentType = null, minGrossUsd = 1L)::allows))
        val gson = Gson()
        val packet = gson.fromJson(gson.toJson(Packet.deck(MovieBatch(films, false), false)), Packet::class.java)
        assertEquals(films, packet.batch().movies)
        val old = gson.fromJson("""{"id":"old","title":"Один","year":2000,"minutes":90,"genres":[],"description":""}""",
            Movie::class.java)
        assertTrue(old.isValid())
        assertEquals(ContentType.MOVIE, old.kind)
    }

    @Test fun anyTypeAndUnrestrictedRuntimeMatchTheServerBounds() {
        val short = movie.copy(minutes = 58)
        val longFilm = movie.copy(minutes = 367)
        val anyType = Selection(filters = MovieFilters(contentType = null))
        assertTrue(anyType.allows(short))
        assertFalse(anyType.allows(longFilm))
        assertEquals(1, serverCatalog.request(anyType, null)["minMinutes"].asInt)
        assertFalse(Selection().allows(short))
        assertFalse(Selection().allows(longFilm))
        val anyLength = Selection(maxMinutes = Selection.ANY_DURATION)
        assertTrue(anyLength.allows(short) && anyLength.allows(longFilm))
        assertEquals(1, serverCatalog.request(anyLength, null)["minMinutes"].asInt)
        assertEquals(1500, serverCatalog.request(anyLength, null)["maxMinutes"].asInt)
    }

    @Test fun seriesCanBeFilteredSavedAndSentToTheSecondPhone() {
        val json = """{"movies":[{"id":"tmdb:tv:12","type":"anime-series","isSeries":true,"title":"Аниме",
            "minutes":23,"year":2024,"series":{"seasons":1,"episodes":8,"endYear":2025,
            "status":"ENDED","miniSeries":true,"estimatedRuntime":false}}]}"""
        val show = CloudflareResponse.parse(json.reader()).movies.single()
        val filter = MovieFilters(contentType = null, completedOnly = true, miniSeriesOnly = true)
        assertTrue(filter.allows(show) && show.episodic)
        assertFalse(filter.allows(movie))
        assertFalse(filter.allows(show.copy(series = show.series!!.copy(status = SeriesStatus.CANCELED))))
        assertFalse(filter.selectType(ContentType.MOVIE).completedOnly)
        assertNull(MovieFilters(minGrossUsd = 100L).selectType(ContentType.SERIES).minGrossUsd)
        val request = serverCatalog.request(Selection(filters = filter), null)
        for (key in listOf("includeSeries", "completedOnly", "miniSeriesOnly")) assertTrue(request[key].asBoolean)
        val gson = Gson()
        val packet = gson.fromJson(gson.toJson(Packet.deck(MovieBatch(listOf(show), false), false)), Packet::class.java)
        assertEquals(show, packet.batch().movies.single())
        assertEquals(show, gson.fromJson(gson.toJson(show), Movie::class.java))
    }

    @Test fun demoSupportsEachTypeAndBothAnimeDurations() = runBlocking {
        for (type in ContentType.entries) {
            val titles = testCatalog.load(Selection(filters = MovieFilters(contentType = type)), null).movies
            assertTrue(titles.isNotEmpty())
            assertTrue(titles.all { it.kind == type })
        }
        val anime = Selection(maxMinutes = 30, filters = MovieFilters(contentType = ContentType.ANIME_SERIES))
        assertEquals("sample:journey", testCatalog.load(anime, null).movies.single().id)
        val query = serverCatalog.request(anime.forOnlineCatalog(), null)
        assertEquals("anime-series", query["contentType"].asString)
        assertEquals(30, query["maxMinutes"].asInt)
        val all = Selection(filters = MovieFilters(contentType = null))
        assertEquals(25, testCatalog.load(all, null).movies.size)
    }
}
