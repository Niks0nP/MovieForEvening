package com.niks0n.movieforevening.data.room

import com.niks0n.movieforevening.data.catalog.CatalogError
import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.data.catalog.MoviePool
import com.niks0n.movieforevening.model.MovieBatch
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private data class Event(val fromPeer: Boolean, val packet: Packet)

/** Keep the same socket across matches and batches. Only the owner loads new movies. */
internal class Session : Closeable {
    private val resources = ConcurrentLinkedQueue<Closeable>()
    private val events = Channel<Event>(128)
    @Volatile private var closed = false

    fun <T : Closeable> track(resource: T): T {
        resources.add(resource)
        if (closed) {
            resource.close()
            throw IOException("Closed")
        }
        return resource
    }

    fun release(resource: Closeable) {
        resources.remove(resource)
        runCatching { resource.close() }
    }

    fun like(id: String) { events.trySend(Event(false, Packet("like", id))) }
    fun done() { events.trySend(Event(false, Packet("done"))) }
    fun more() { events.trySend(Event(false, Packet("more"))) }
    fun finish() { events.trySend(Event(false, Packet("finish"))) }

    // Socket I/O and the single, ordered stream of game events run on Dispatchers.IO.
    suspend fun play(
        wire: Wire,
        initial: MovieBatch,
        pool: MoviePool?,
        update: suspend (RoomUpdate) -> Unit,
    ): Unit = coroutineScope {
        val reader = launch(Dispatchers.IO) {
            try {
                while (true) {
                    val message = if (pool == null) wire.read() else wire.read(1024)
                    events.send(Event(true, message))
                }
            } catch (_: IOException) {
                events.trySend(Event(true, Packet("disconnected")))
            }
        }
        try {
            if (pool == null) joinGame(wire, initial, update)
            else hostGame(wire, initial, pool, update)
        } finally {
            reader.cancel()
            wire.close()
        }
    }

    private suspend fun joinGame(wire: Wire, initial: MovieBatch, update: suspend (RoomUpdate) -> Unit) {
        var batch = initial
        for ((remote, message) in events) {
            if (!remote) {
                wire.write(message)
                continue
            }
            when (message.kind) {
                "match" -> {
                    val movie = batch.movies.firstOrNull { it.id == message.id }
                        ?: throw RoomError(RoomIssue.UNKNOWN_MOVIE)
                    update(RoomUpdate.Match(movie))
                }
                "complete" -> update(RoomUpdate.Complete)
                "ready" -> update(RoomUpdate.PeerReady)
                "loading" -> update(RoomUpdate.Loading)
                "deck" -> {
                    batch = message.batch()
                    update(RoomUpdate.Loaded(batch))
                }
                "empty" -> update(RoomUpdate.Loaded(null))
                "failed" -> {
                    val issue = CatalogIssue.entries.firstOrNull { it.name == message.id } ?: CatalogIssue.LOAD
                    update(RoomUpdate.Failed(issue, message.status))
                }
                "ended" -> return
                "disconnected" -> throw disconnected()
                else -> throw RoomError(RoomIssue.HOST_RESPONSE)
            }
        }
    }

    private suspend fun hostGame(
        wire: Wire,
        initial: MovieBatch,
        pool: MoviePool,
        update: suspend (RoomUpdate) -> Unit,
    ) {
        var round = Round(initial.movies)
        var hasMore = initial.hasMore
        val ready = mutableSetOf<Int>()
        for ((remote, message) in events) {
            val player = if (remote) 1 else 0
            when (message.kind) {
                "like", "done" -> {
                    if (round.isOver) continue
                    val id = if (message.kind == "done") null else checkNotNull(message.id)
                    round.vote(player, id)?.let { movie ->
                        wire.write(Packet("match", movie.id))
                        update(RoomUpdate.Match(movie))
                    }
                    if (round.isOver) {
                        wire.write(Packet("complete"))
                        update(RoomUpdate.Complete)
                    }
                }
                "more" -> {
                    if (!round.isOver || !hasMore || !ready.add(player)) continue
                    if (ready.size == 1) {
                        if (remote) update(RoomUpdate.PeerReady) else wire.write(Packet("ready"))
                        continue
                    }
                    ready.clear()
                    wire.write(Packet("loading"))
                    update(RoomUpdate.Loading)
                    val batch = try {
                        pool.nextBatch()
                    } catch (e: CatalogError) {
                        wire.write(Packet("failed", e.issue.name, status = e.status))
                        update(RoomUpdate.Failed(e.issue, e.status))
                        continue
                    }
                    hasMore = batch?.hasMore == true
                    if (batch == null) wire.write(Packet("empty"))
                    else {
                        round = Round(batch.movies)
                        wire.write(Packet.deck(batch, pool.demo))
                    }
                    update(RoomUpdate.Loaded(batch))
                }
                "finish" -> {
                    wire.write(Packet("ended"))
                    return
                }
                "disconnected" -> throw disconnected()
                else -> throw RoomError(RoomIssue.GUEST_COMMAND)
            }
        }
    }

    private fun disconnected() = RoomError(RoomIssue.LOST_CONNECTION)

    override fun close() {
        closed = true
        events.close()
        resources.forEach { runCatching { it.close() } }
        resources.clear()
    }
}
