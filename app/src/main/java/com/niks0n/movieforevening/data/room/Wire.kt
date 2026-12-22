package com.niks0n.movieforevening.data.room

import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Socket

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
        if (length !in 1..limit) throw RoomError(RoomIssue.MESSAGE_FORMAT)
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return try {
            gson.fromJson(bytes.toString(Charsets.UTF_8), Packet::class.java)
                ?: throw RoomError(RoomIssue.ROOM_DATA)
        } catch (_: JsonParseException) {
            throw RoomError(RoomIssue.ROOM_DATA)
        }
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
        if (welcome.kind == "rejected") throw RoomError(RoomIssue.REJECTED)
        if (welcome.kind == "upgrade") throw RoomError(RoomIssue.UPGRADE)
        return welcome
    }

    override fun close() = socket.close()

    private companion object { const val MAX_PACKET = 512 * 1024 }
}
