package com.niks0n.movieforevening.data.room

import com.niks0n.movieforevening.data.catalog.CatalogError
import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.data.catalog.CatalogPage
import com.niks0n.movieforevening.data.catalog.MovieCatalog
import com.niks0n.movieforevening.data.catalog.MoviePool
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.testing.testCatalog
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomSessionTest {
    private val deck = testCatalog.movies.take(3)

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
                    throw CatalogError(CatalogIssue.OFFLINE)
                }
                else -> CatalogPage(deck)
            }
        }
        exercisePair(source) { host, guest, a, b ->
            host.done()
            guest.done()
            for (events in listOf(a, b)) assertEquals(RoomUpdate.Complete, events.receive())
            for (result in listOf(RoomUpdate.Failed(CatalogIssue.OFFLINE), RoomUpdate.Loaded(null))) {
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
            else CatalogPage(deck + testCatalog.movies[3])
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
}
