package com.niks0n.movieforevening

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

class EveningTest {
    private val deck = SampleCatalog.movies.take(3)

    @Test fun filtersAndQuery() {
        val filter = Selection(setOf("Комедия"), 100)
        val query = PoiskKinoCatalog.urlFor(filter)
        assertTrue(query.contains("movieLength=65-100"))
        assertTrue(query.contains("genres.name=%D0%BA"))
        assertTrue(query.contains("selectFields=poster"))
        assertTrue(SampleCatalog.movies.filter(filter::allows).all { it.minutes <= 100 && "Комедия" in it.genres })
        assertTrue(SampleCatalog.movies.all(Movie::isValid))
    }

    @Test fun severalGenresMatchEitherWithDurationAndNoDuplicates() = runBlocking {
        val choice = Selection(setOf("Комедия", "Фантастика"), 120)
        val comedy = SampleCatalog.movies.first { it.art == "hotel" }
        val sciFi = SampleCatalog.movies.first { it.art == "arrival" }
        val both = SampleCatalog.movies.first { it.art == "truman" }
        val movies = SampleCatalog.load(choice)
        assertTrue(comedy in movies && sciFi in movies)
        assertEquals(1, movies.count { it.id == both.id })
        assertFalse(movies.any { it.minutes > 120 || it.art == "train" })
        assertTrue(choice.allows(sciFi.copy(genres = listOf("фантастика"))))
        val params = PoiskKinoCatalog.urlFor(choice).substringAfter('?').split('&')
            .filter { it.startsWith("genres.name=") }
            .map { java.net.URLDecoder.decode(it.substringAfter('='), "UTF-8") }
        assertEquals(listOf("комедия", "фантастика"), params.sorted())
    }

    @Test fun removingOneOrAllGenresKeepsDuration() {
        val initial = Selection(maxMinutes = 100)
        val two = initial.toggleGenre("Драма").toggleGenre("Комедия")
        val one = two.toggleGenre("Драма")
        assertEquals(setOf("Комедия"), one.genres)
        assertEquals(initial, one.toggleGenre("Комедия"))
        assertEquals(initial, two.toggleGenre(null))
        assertFalse(PoiskKinoCatalog.urlFor(two.toggleGenre(null)).contains("genres.name="))
    }

    @Test fun parsePoiskKinoWithoutAssumingCompleteResults() {
        val good = """{"id":123,"name":"Кино","year":2024,"movieLength":107,"genres":[{"name":"драма"}],"rating":{"kp":7.8},"poster":{"url":"https://example.org/a.jpg"}}"""
        val movies = PoiskKinoCatalog.parse("""{"docs":[null,{"name":null},$good,$good],"next":"abc"}""")
        assertEquals(1, movies.size)
        assertEquals("kp:123", movies.single().id)
        assertEquals("Драма", movies.single().genres.first())
        assertEquals("https://example.org/a.jpg", movies.single().poster)
        assertEquals(7.8, movies.single().rating!!, 0.001)
        assertTrue(PoiskKinoCatalog.parse("""{"docs":[]}""").isEmpty())
    }

    @Test fun onlyTwoDifferentPlayersCanMatch() {
        val round = Round(deck)
        round.vote(0, "fake")
        round.vote(1, "fake")
        round.vote(0, deck[0].id)
        round.vote(0, deck[0].id)
        round.vote(1, deck[1].id)
        assertFalse(round.isOver)
        round.vote(0, null)
        round.vote(1, deck[0].id)
        assertTrue(round.isOver)
        assertEquals(deck[0], round.result)
    }

    @Test fun privateAddressesOnly() {
        assertNull(privateAddress("127.0.0.1"))
        assertNull(privateAddress("8.8.8.8"))
        assertNull(privateAddress("192.168.3.400"))
        assertNotNull(privateAddress("192.168.1.1"))
    }

    @Test(timeout = 10000) fun sharedDeckAndMatchOverRealSockets() = runBlocking {
        exercisePair(true)
    }

    @Test(timeout = 10000) fun finishWithNoMutualLikes() = runBlocking {
        exercisePair(false)
    }

    private suspend fun exercisePair(match: Boolean) = withTimeout(7000) {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            Session().use { host ->
                Session().use { guest ->
                    val first = async(Dispatchers.IO) {
                        val wire = Wire(host.track(server.accept().apply { soTimeout = 4000 }))
                        check(wire.accept("394035"))
                        wire.write(Packet("deck", movies = deck, demo = true))
                        host.play(wire, true, deck)
                    }
                    val second = async(Dispatchers.IO) {
                        val wire = Wire(guest.track(Socket(server.inetAddress, server.localPort).apply { soTimeout = 4000 }))
                        val received = wire.join("394035")
                        assertEquals(deck, received.movies)
                        assertTrue(received.demo)
                        guest.play(wire, false, received.movies!!)
                    }
                    host.like(deck[2].id)
                    host.done()
                    guest.like(deck[0].id)
                    if (match) guest.like(deck[2].id)
                    guest.done()
                    val expected = if (match) deck[2] else null
                    assertEquals(expected, first.await())
                    assertEquals(expected, second.await())
                }
            }
        }
    }

    @Test(timeout = 6000) fun wrongCodeCannotJoin() {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            Wire(Socket(server.inetAddress, server.localPort)).use { guest ->
                Wire(server.accept()).use { owner ->
                    guest.write(Packet("hello:1", "111111"))
                    assertFalse(owner.accept("222222"))
                    assertEquals("rejected", guest.read().kind)
                }
            }
        }
    }
}
