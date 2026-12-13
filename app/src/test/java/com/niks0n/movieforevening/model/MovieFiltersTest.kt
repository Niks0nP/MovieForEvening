package com.niks0n.movieforevening.model

import com.google.gson.Gson
import com.niks0n.movieforevening.data.catalog.PoiskKinoCatalog
import com.niks0n.movieforevening.data.room.Packet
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
        val query = PoiskKinoCatalog.urlFor(selection).substringAfter('?').split('&')
        listOf("type=movie", "rating.kp=7.5-10", "rating.imdb=8.0-10", "year=2014-2016",
            "ageRating=0-12", "fees.world.value=500000000-999999999999", "movieLength=65-150",
            "selectFields=rating", "selectFields=fees", "selectFields=ageRating",
            "selectFields=seriesLength", "selectFields=type").forEach { assertTrue(it, it in query) }
        assertEquals(2, query.count { it.startsWith("genres.name=") })
        assertEquals(query + "next=second", PoiskKinoCatalog.urlFor(selection, "second").substringAfter('?').split('&'))
    }

    @Test fun disabledFiltersAreOmittedAndZeroPlusIsNotUnrestricted() {
        val any = MovieFilters(contentType = null, minKp = null)
        val query = PoiskKinoCatalog.urlFor(Selection(filters = any)).substringAfter('?').split('&')
        val keys = query.map { it.substringBefore('=') }
        assertTrue(keys.none { it in listOf("type", "rating.kp", "rating.imdb", "year", "ageRating",
            "fees.world.value", "seriesLength", "movieLength") })
        val zero = any.copy(maxAge = 0, yearFrom = 2014, yearTo = 2014)
        val exact = PoiskKinoCatalog.urlFor(Selection(filters = zero)).split('&')
        assertTrue("ageRating=0" in exact && "year=2014" in exact)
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
        assertTrue(PoiskKinoCatalog.urlFor(Selection(filters = filters.copy(yearFrom = null)))
            .contains("year=1880-2016"))
    }

    @Test fun episodeRuntimeTakesPriorityAndFilmLengthIsNotRequired() {
        val series = Selection(maxMinutes = 30, filters = MovieFilters(contentType = ContentType.ANIMATED_SERIES))
        val query = PoiskKinoCatalog.urlFor(series)
        assertTrue("type=animated-series" in query && "seriesLength=1-30" in query)
        assertFalse(query.contains("movieLength="))
        val title = """{"name":"Серия","type":"animated-series","seriesLength":24,"rating":{"kp":8},"year":2024"""
        val movies = PoiskKinoCatalog.parse("""{"docs":[$title,"id":1},$title,"id":2,"movieLength":150}]}""").movies
        assertEquals(2, movies.size)
        assertTrue(movies.all { it.minutes == 24 && it.episodic && series.allows(it) })
        assertFalse(series.allows(movies.first().copy(minutes = 31)))
        assertFalse(Selection().allows(movies.first()))
    }

    @Test fun ratingsFeesAndTypesSurviveJsonAndOldSavedFilmsRemainValid() {
        val doc = """{"name":"Кино","type":"cartoon","movieLength":94,"year":2024,"ageRating":"6",
            "rating":{"kp":7.6,"imdb":8.3},"fees":{"world":{"value":3200000000,"currency":"USD"}}"""
        val eur = doc.replace("USD", "€")
        val missing = doc.replace("USD", "")
        val films = PoiskKinoCatalog.parse("""{"docs":[$doc,"id":1},$eur,"id":2},$missing,"id":3}]}""").movies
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

    @Test fun demoSupportsEachTypeAndBothAnimeDurations() = runBlocking {
        for (type in ContentType.entries) {
            val titles = testCatalog.load(Selection(filters = MovieFilters(contentType = type)), null).movies
            assertTrue(titles.isNotEmpty())
            assertTrue(titles.all { it.kind == type })
        }
        val anime = Selection(maxMinutes = 30, filters = MovieFilters(contentType = ContentType.ANIME))
        assertEquals("sample:journey", testCatalog.load(anime, null).movies.single().id)
        assertTrue(PoiskKinoCatalog.urlFor(anime).contains("type=anime"))
        val all = Selection(filters = MovieFilters(contentType = null))
        assertEquals(25, testCatalog.load(all, null).movies.size)
    }
}
