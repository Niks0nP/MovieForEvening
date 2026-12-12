package com.niks0n.movieforevening

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.time.Duration.Companion.milliseconds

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
        val movies = SampleCatalog.load(choice, null).movies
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
        val page = PoiskKinoCatalog.parse("""{"docs":[null,{"name":null},$good,$good],"next":"abc","hasNext":true}""")
        assertEquals("abc", page.next)
        val movies = page.movies
        assertEquals(1, movies.size)
        assertEquals("kp:123", movies.single().id)
        assertEquals("Драма", movies.single().genres.first())
        assertEquals("https://example.org/a.jpg", movies.single().poster)
        assertEquals(7.8, movies.single().rating!!, 0.001)
        assertTrue(PoiskKinoCatalog.parse("""{"docs":[]}""").movies.isEmpty())
    }

    @Test fun onlyTwoDifferentPlayersCanMatch() {
        val round = Round(deck)
        round.vote(0, "fake")
        round.vote(1, "fake")
        round.vote(0, deck[0].id)
        round.vote(0, deck[0].id)
        round.vote(1, deck[1].id)
        assertEquals(deck[1], round.vote(0, deck[1].id))
        assertNull(round.vote(0, deck[1].id))
        assertFalse(round.isOver)
        round.vote(0, null)
        assertEquals(deck[0], round.vote(1, deck[0].id))
        assertFalse(round.isOver)
        assertNull(round.vote(1, deck[0].id))
        round.vote(1, null)
        assertTrue(round.isOver)
    }

    @Test fun privateAddressesOnly() {
        assertNull(privateAddress("127.0.0.1"))
        assertNull(privateAddress("8.8.8.8"))
        assertNull(privateAddress("192.168.3.400"))
        assertNotNull(privateAddress("192.168.1.1"))
    }

    @Test(timeout = 10000) fun sharedDeckAndMatchesAcrossBatches() = runBlocking {
        exercisePair { host, guest, a, b ->
            host.like(deck[2].id)
            host.like(deck[1].id)
            host.done()
            guest.like(deck[1].id)
            guest.like(deck[2].id)
            guest.done()
            for (updates in listOf(a, b)) {
                assertEquals(RoomUpdate.Match(deck[1]), updates.receive())
                assertEquals(RoomUpdate.Match(deck[2]), updates.receive())
                assertEquals(RoomUpdate.Complete, updates.receive())
            }
            guest.more()
            guest.more()
            assertEquals(RoomUpdate.PeerReady, a.receive())
            host.more()
            assertEquals(RoomUpdate.Loading, a.receive())
            assertEquals(RoomUpdate.Loading, b.receive())
            val next = (a.receive() as RoomUpdate.Loaded).batch!!
            assertEquals(RoomUpdate.Loaded(next), b.receive())
            assertFalse(next.hasMore)
            assertFalse(next.movies.any { it in deck })
            val film = next.movies.first()
            guest.like(film.id)
            guest.done()
            host.like(film.id)
            host.done()
            for (updates in listOf(a, b)) {
                assertEquals(RoomUpdate.Match(film), updates.receive())
                assertEquals(RoomUpdate.Complete, updates.receive())
            }
            host.finish()
        }
    }

    @Test(timeout = 10000) fun finishWithNoMutualLikes() = runBlocking {
        exercisePair { host, guest, a, b ->
            host.like(deck[2].id)
            host.done()
            guest.like(deck[0].id)
            guest.done()
            assertEquals(RoomUpdate.Complete, a.receive())
            assertEquals(RoomUpdate.Complete, b.receive())
            host.more()
            assertEquals(RoomUpdate.PeerReady, b.receive())
            guest.finish()
        }
    }

    @Test(timeout = 10000) fun guestCanStopAtFirstMatch() = runBlocking {
        exercisePair { host, guest, a, b ->
            host.like(deck[0].id)
            guest.like(deck[0].id)
            assertEquals(RoomUpdate.Match(deck[0]), a.receive())
            assertEquals(RoomUpdate.Match(deck[0]), b.receive())
            guest.finish()
        }
    }

    @Test(timeout = 10000) fun retryAfterFailedPageAndStopOnDuplicateTail() = runBlocking {
        var failed = false
        val source = MovieCatalog { _, cursor ->
            when {
                cursor == null -> CatalogPage(deck, "more")
                !failed -> {
                    failed = true
                    throw CatalogError("Нет сети")
                }
                else -> CatalogPage(deck)
            }
        }
        exercisePair(source) { host, guest, a, b ->
            host.done()
            guest.done()
            for (events in listOf(a, b)) assertEquals(RoomUpdate.Complete, events.receive())
            for (result in listOf(RoomUpdate.Failed("Нет сети"), RoomUpdate.Loaded(null))) {
                host.more()
                assertEquals(RoomUpdate.PeerReady, b.receive())
                guest.more()
                for (events in listOf(a, b)) {
                    assertEquals(RoomUpdate.Loading, events.receive())
                    assertEquals(result, events.receive())
                }
            }
            host.finish()
        }
    }

    private suspend fun exercisePair(
        catalog: MovieCatalog = MovieCatalog { _, cursor ->
            if (cursor == null) CatalogPage(deck, "more")
            else CatalogPage(deck + SampleCatalog.movies[3])
        },
        play: suspend (Session, Session, Channel<RoomUpdate>, Channel<RoomUpdate>) -> Unit,
    ) = withTimeout(7000.milliseconds) {
        val pool = MoviePool(catalog, Selection())
        val initial = pool.nextBatch()!!
        val a = Channel<RoomUpdate>(16)
        val b = Channel<RoomUpdate>(16)
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            Session().use { host ->
                Session().use { guest ->
                    val first = async(Dispatchers.IO) {
                        val wire = Wire(host.track(server.accept().apply { soTimeout = 4000 }))
                        check(wire.accept("394035"))
                        wire.write(Packet.deck(initial, true))
                        host.play(wire, initial, pool) { a.send(it) }
                    }
                    val second = async(Dispatchers.IO) {
                        val wire = Wire(guest.track(Socket(server.inetAddress, server.localPort).apply { soTimeout = 4000 }))
                        val received = wire.join("394035")
                        assertEquals(initial, received.batch())
                        assertTrue(received.demo)
                        guest.play(wire, received.batch(), null) { b.send(it) }
                    }
                    play(host, guest, a, b)
                    first.await()
                    second.await()
                }
            }
        }
    }

    @Test(timeout = 6000) fun wrongCodeCannotJoin() {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            Wire(Socket(server.inetAddress, server.localPort)).use { guest ->
                Wire(server.accept()).use { owner ->
                    guest.write(Packet("hello:2", "111111"))
                    assertFalse(owner.accept("222222"))
                    assertEquals("rejected", guest.read().kind)
                }
            }
        }
    }
}
