package com.niks0n.movieforevening.data.room

import android.os.Bundle
import androidx.test.platform.app.InstrumentationRegistry
import com.niks0n.movieforevening.data.catalog.CloudflareCatalog
import com.niks0n.movieforevening.data.catalog.MoviePool
import com.niks0n.movieforevening.data.catalog.SampleCatalog
import com.niks0n.movieforevening.model.MovieBatch
import com.niks0n.movieforevening.model.Selection
import java.net.DatagramSocket
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

/** Run on two devices. The host reports the invitation to the instrumentation runner only. */
class OnlineRoomPairTest {
    @Test fun shareTwoDecksAndMatchOncePerDeck() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        val role = args.getString("pairRole")
        assumeTrue(role == "host" || role == "guest")
        val owner = role == "host"
        val demo = args.getString("pairDemo") == "true"
        val batchSize = if (demo) 5 else 40
        val runner = InstrumentationRegistry.getInstrumentation()
        val context = runner.targetContext
        val broadcastOnly = args.getString("pairBroadcastOnly") == "true"
        val room = RoomRepository(if (broadcastOnly) WifiRoom(context) { null } else WifiRoom(context))
        val session = Session()
        val seen = linkedSetOf<String>()
        val matched = mutableListOf<String>()
        var firstId = ""
        var rounds = 0

        fun vote(batch: MovieBatch) {
            assertEquals(batchSize, batch.movies.size)
            val prefix = if (demo) "sample:" else "tmdb:"
            assertTrue(batch.movies.all { it.id.startsWith(prefix) && !it.testData && seen.add(it.id) })
            firstId = batch.movies.first().id
            session.like(firstId)
            session.done()
        }

        fun update(event: RoomUpdate) {
            when (event) {
                is RoomUpdate.Waiting -> runner.sendStatus(2, Bundle().apply {
                    putString("pairCode", event.invitation.code)
                    putString("pairAddress", event.invitation.address)
                })
                is RoomUpdate.Started -> {
                    assertEquals(demo, event.demo)
                    vote(event.batch)
                }
                is RoomUpdate.Match -> {
                    assertEquals(firstId, event.movie.id)
                    matched += event.movie.id
                }
                RoomUpdate.Complete -> {
                    rounds++
                    assertEquals(rounds, matched.size)
                    if (rounds == 1) session.more() else if (owner) session.finish()
                }
                is RoomUpdate.Loaded -> vote(checkNotNull(event.batch))
                is RoomUpdate.Failed -> error(event.issue.name)
                RoomUpdate.PeerReady, RoomUpdate.Loading -> Unit
            }
        }

        val connection = async {
            if (owner) {
                if (args.getString("pairNsdOnly") == "true") {
                    // Occupy only the UDP port. The TCP room must still be discoverable by DNS-SD.
                    session.track(DatagramSocket(ROOM_PORT))
                }
                val catalog = if (demo) SampleCatalog(context::getString) else CloudflareCatalog(context::getString, "ru")
                val pool = MoviePool(catalog, Selection())
                room.host(session, pool, checkNotNull(pool.nextBatch()), ::update)
            } else {
                room.join(session, checkNotNull(args.getString("pairCode")), args.getString("pairAddress").orEmpty(), ::update)
            }
        }
        session.use { session ->
            withTimeout(90_000.milliseconds) { connection.await() }
        }
        assertEquals(2, rounds)
        assertEquals(2 * batchSize, seen.size)
        assertEquals(2, matched.distinct().size)
        runner.sendStatus(2, Bundle().apply {
            putString("pairDecks", seen.joinToString(","))
            putString("pairMatches", matched.joinToString(","))
        })
    }
}
