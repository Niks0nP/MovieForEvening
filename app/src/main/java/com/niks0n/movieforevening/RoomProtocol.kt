package com.niks0n.movieforevening

import androidx.annotation.StringRes
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.Socket
import java.util.concurrent.ConcurrentLinkedQueue

// A single owner serializes the two streams of votes, including simultaneous likes.
internal class Round(movies: List<Movie>) {
    private val byId = movies.associateBy { it.id }
    private val likes = List(2) { mutableSetOf<String>() }
    private val finished = mutableSetOf<Int>()
    val isOver get() = finished.size == 2

    fun vote(player: Int, id: String?): Movie? {
        if (player in finished) return null
        if (id == null) {
            finished += player
        } else if (id in byId && likes[player].add(id) && id in likes[1 - player]) {
            return byId[id]
        }
        return null
    }
}

internal sealed interface RoomUpdate {
    data class Match(val movie: Movie) : RoomUpdate
    data object Complete : RoomUpdate
    data object PeerReady : RoomUpdate
    data object Loading : RoomUpdate
    data class Loaded(val batch: MovieBatch?) : RoomUpdate
    data class Failed(val issue: CatalogIssue, val status: Int? = null) : RoomUpdate
}

internal class RoomError(@StringRes val text: Int) : IOException()

internal class Packet(
    val kind: String,
    val id: String? = null,
    val movies: List<Movie>? = null,
    val demo: Boolean = false,
    val hasMore: Boolean = false,
    val status: Int? = null,
) {
    fun batch(): MovieBatch {
        if (kind != "deck" || movies == null || movies.size !in 1..ONLINE_BATCH_SIZE ||
            !movies.all(Movie::isValid) || movies.distinctBy { it.id }.size != movies.size
        ) throw RoomError(R.string.error_deck)
        return MovieBatch(movies, hasMore)
    }

    companion object {
        fun deck(batch: MovieBatch, demo: Boolean) =
            Packet("deck", movies = batch.movies, demo = demo, hasMore = batch.hasMore)
    }
}

internal class Wire(private val socket: Socket) : Closeable {
    private val input = DataInputStream(socket.getInputStream().buffered())
    private val output = DataOutputStream(socket.getOutputStream().buffered())
    private val gson = Gson()

    fun write(message: Packet) {
        val bytes = gson.toJson(message).toByteArray()
        require(bytes.size in 1..MAX_PACKET)
        output.writeInt(bytes.size)
        output.write(bytes)
        output.flush()
    }

    fun read(limit: Int = MAX_PACKET): Packet {
        val length = input.readInt()
        if (length !in 1..limit) throw RoomError(R.string.error_message_format)
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return gson.fromJson(bytes.toString(Charsets.UTF_8), Packet::class.java)
            ?: throw RoomError(R.string.error_room_data)
    }

    fun accept(code: String): Boolean {
        val hello = read(512)
        val accepted = hello.kind == "hello:2" && hello.id == code
        if (!accepted) write(Packet(if (hello.kind != "hello:2") "upgrade" else "rejected"))
        return accepted
    }

    fun join(code: String): Packet {
        write(Packet("hello:2", code))
        val welcome = read()
        if (welcome.kind == "rejected") throw RoomError(R.string.error_rejected)
        if (welcome.kind == "upgrade") throw RoomError(R.string.error_upgrade)
        return welcome
    }

    override fun close() = socket.close()

    private companion object { const val MAX_PACKET = 512 * 1024 }
}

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
                        ?: throw RoomError(R.string.error_unknown_movie)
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
                else -> throw RoomError(R.string.error_host_response)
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
                else -> throw RoomError(R.string.error_guest_command)
            }
        }
    }

    private fun disconnected() = RoomError(R.string.error_lost_connection)

    override fun close() {
        closed = true
        events.close()
        resources.forEach { runCatching { it.close() } }
        resources.clear()
    }
}
