package com.niks0n.movieforevening.data.network

import coil3.network.NetworkHeaders
import coil3.network.NetworkRequest
import com.google.gson.JsonParser
import com.niks0n.movieforevening.data.catalog.CatalogError
import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.data.catalog.CloudflareCatalog
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.defaults
import com.niks0n.movieforevening.testing.stringLookup
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MovieNetworkTest {
    @get:Rule
    val server = MockWebServer()

    private val network by lazy { MovieNetwork(server.url("/v1/").toString()) }

    private fun catalog(mood: Mood? = null) = CloudflareCatalog(
        text = stringLookup(defaults),
        language = "ru",
        mood = mood,
        api = network.catalog,
    )

    @Test
    fun extendedDetailsAreOptInAndMatchOnlyTheRequestedId() = runBlocking {
        server.enqueue(MockResponse().setBody("""
            {
                "movie": {
                    "id":"tmdb:42","title":"Dune","year":2021,"minutes":155,"type":"movie",
                    "countries":["US","CA"],"imdbRating":8.0,"rating":9.1,"tmdbRating":7.7
                },
                "details": {
                    "imdbVotes":1596,"releaseDate":"2021-09-15","budgetUsd":165000000,
                    "cast":[{"name":"Актёр","character":"Пол"}],
                    "related":[{"id":"tmdb:43","title":"Часть 2","year":2024}]
                }
            }
        """.trimIndent()))
        val result = network.catalog.details("tmdb:42", "ru")
        val data = requireNotNull(result.forId("tmdb:42"))
        assertEquals(null, result.forId("tmdb:tv:42"))
        assertEquals(8.0, data.movie.imdbRating)
        assertEquals(null, data.movie.rating)
        assertEquals(listOf("US", "CA"), data.countries)
        assertEquals(1596L, data.info.imdbVotes)
        assertEquals("Пол", data.info.cast.single().character)
        assertTrue(data.info.directors.isEmpty())
        assertEquals("tmdb:43", data.info.related.single().id)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        val url = requireNotNull(request.requestUrl)
        assertEquals(listOf("v1", "movies", "tmdb:42"), url.pathSegments)
        assertEquals("1", url.queryParameter("extended"))
        assertEquals("ru", url.queryParameter("language"))
    }

    @Test
    fun moviesAndMoodsKeepSeparatePayloadsAndCursors() = runBlocking {
        val card = """{"id":"tmdb:23","title":"Кино","year":2024,"minutes":110,"type":"movie"}"""
        server.enqueue(MockResponse().setBody("""{"movies":[$card,$card],"nextCursor":"abc","hasMore":true}"""))
        server.enqueue(MockResponse().setBody("""{"movies":[]}"""))

        val page = catalog().load(Selection(), "a+b/=")
        assertEquals("Кино", page.movies.single().title)
        assertEquals("abc", page.next)
        val movies = server.takeRequest()
        assertEquals("POST", movies.method)
        assertEquals("/v1/movies", movies.path)
        assertEquals("application/json", movies.getHeader("Accept"))
        assertTrue(movies.getHeader("Content-Type")!!.startsWith("application/json"))
        val filters = JsonParser.parseString(movies.body.readUtf8()).asJsonObject
        assertEquals("a+b/=", filters["cursor"].asString)
        assertEquals("ru", filters["language"].asString)
        assertTrue(filters.has("maxMinutes"))

        catalog(Mood.LAUGH).load(Selection(), page.next)
        val moods = server.takeRequest()
        assertEquals("POST", moods.method)
        assertEquals("/v1/moods", moods.path)
        val choice = JsonParser.parseString(moods.body.readUtf8()).asJsonObject
        assertEquals("laugh", choice["mood"].asString)
        assertEquals("abc", choice["cursor"].asString)
        assertFalse(choice.has("maxMinutes"))
    }

    @Test
    fun redirectsQuotaServerAndMalformedResponsesStayDistinct() = runBlocking {
        val api = catalog()

        suspend fun failure(response: MockResponse): CatalogError {
            server.enqueue(response)
            return runCatching { api.load(Selection(), null) }.exceptionOrNull() as CatalogError
        }

        val redirect = MockResponse().setResponseCode(302).setHeader("Location", "/elsewhere")
        assertEquals(302, failure(redirect).status)
        assertEquals(CatalogIssue.QUOTA, failure(MockResponse().setResponseCode(429)).issue)
        val unavailable = failure(MockResponse().setResponseCode(503))
        assertEquals(CatalogIssue.HTTP, unavailable.issue)
        assertEquals(503, unavailable.status)
        assertEquals(CatalogIssue.CATALOG_RESPONSE, failure(MockResponse().setBody("invalid")).issue)
        assertEquals(4, server.requestCount)
    }

    @Test
    fun statisticsAndPosterStreamUseRetrofitAndPreserveCacheHeaders() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"stats":{"catalogTotal":42}}"""))
        assertEquals(42, network.catalog.stats().stats.catalogTotal)
        assertEquals("/v1/stats", server.takeRequest().path)

        server.enqueue(MockResponse().setHeader("ETag", "new").setBody("image bytes"))
        val request = NetworkRequest(
            url = server.url("/posters/w500/example.jpg").toString(),
            headers = NetworkHeaders.Builder().add("If-None-Match", "old").build(),
        )

        RetrofitPosterClient(network.posters).executeRequest(request) { response ->
            assertEquals(200, response.code)
            assertEquals("new", response.headers["ETag"])
            val buffer = Buffer()
            checkNotNull(response.body).writeTo(buffer)
            assertEquals("image bytes", buffer.readUtf8())
        }

        val poster = server.takeRequest()
        assertEquals("GET", poster.method)
        assertEquals("/posters/w500/example.jpg", poster.path)
        assertEquals("old", poster.getHeader("If-None-Match"))
    }
}
