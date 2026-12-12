package com.niks0n.movieforevening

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
    var result: Movie? = null
        private set
    val isOver get() = result != null || finished.size == 2

    fun vote(player: Int, id: String?) {
        if (isOver || player in finished) return
        if (id == null) {
            finished += player
        } else if (id in byId) {
            likes[player] += id
            if (id in likes[1 - player]) result = byId[id]
        }
    }
}

internal class RoomError(message: String) : IOException(message)

internal class Packet(
    val kind: String,
    val id: String? = null,
    val movies: List<Movie>? = null,
    val demo: Boolean = false,
)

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
        if (length !in 1..limit) throw RoomError("Неверный формат сообщения.")
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return gson.fromJson(bytes.toString(Charsets.UTF_8), Packet::class.java)
            ?: throw RoomError("Не удалось прочитать данные комнаты.")
    }

    fun accept(code: String): Boolean {
        val hello = read(512)
        val accepted = hello.kind == "hello:1" && hello.id == code
        if (!accepted) write(Packet("rejected"))
        return accepted
    }

    fun join(code: String): Packet {
        write(Packet("hello:1", code))
        val welcome = read()
        if (welcome.kind == "rejected") throw RoomError("Код не подошёл. Сверьте его с первым телефоном.")
        val movies = welcome.movies
        if (welcome.kind != "deck" || movies == null || movies.size !in 1..50 ||
            !movies.all(Movie::isValid) || movies.distinctBy { it.id }.size != movies.size
        ) throw RoomError("Не удалось получить подборку. Обновите приложение на обоих телефонах.")
        return welcome
    }

    override fun close() = socket.close()

    private companion object { const val MAX_PACKET = 512 * 1024 }
}

private data class Event(val fromPeer: Boolean, val packet: Packet)

/** The socket only carries the shared deck, positive votes and the final decision. */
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

    // All blocking socket I/O is performed on Dispatchers.IO.
    suspend fun play(wire: Wire, owner: Boolean, movies: List<Movie>): Movie? = coroutineScope {
        val round = Round(movies)
        val reader = launch(Dispatchers.IO) {
            try {
                while (true) events.send(Event(true, wire.read(1024)))
            } catch (_: Exception) {
                events.trySend(Event(true, Packet("disconnected")))
            }
        }
        try {
            for ((remote, message) in events) {
                if (message.kind == "disconnected") throw RoomError("Связь потеряна. Возможно, второй участник вышел.")
                if (!owner) {
                    if (!remote) wire.write(message)
                    else if (message.kind == "result") {
                        return@coroutineScope message.id?.let { id -> movies.first { it.id == id } }
                    } else throw RoomError("Неожиданный ответ от создателя комнаты.")
                } else {
                    val id = when (message.kind) {
                        "like" -> message.id ?: throw IOException("Missing movie")
                        "done" -> null
                        else -> throw IOException("Unexpected vote")
                    }
                    round.vote(if (remote) 1 else 0, id)
                    if (round.isOver) {
                        wire.write(Packet("result", round.result?.id))
                        return@coroutineScope round.result
                    }
                }
            }
            throw IOException("Room closed")
        } finally {
            reader.cancel()
            wire.close()
        }
    }

    override fun close() {
        closed = true
        events.close()
        resources.forEach { runCatching { it.close() } }
        resources.clear()
    }
}
