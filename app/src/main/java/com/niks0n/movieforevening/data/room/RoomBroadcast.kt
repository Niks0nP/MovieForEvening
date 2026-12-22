package com.niks0n.movieforevening.data.room

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.util.UUID
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlin.time.TimeSource

/** Fallback for Wi-Fi networks where DNS-SD fails. The query contains no part of the PIN. */
internal object RoomBroadcast {
    private const val QUERY = "Glyanem?"
    private const val REPLY = "Glyanem!"
    private const val TOKEN_LENGTH = 36

    suspend fun answer(socket: DatagramSocket, subnet: RoomSubnet, prefix: String) {
        val packet = DatagramPacket(ByteArray(64), 64)
        while (currentCoroutineContext().isActive) {
            packet.length = packet.data.size
            socket.receive(packet)
            val source = packet.address as? Inet4Address ?: continue
            if (!subnet.isPeer(source) || packet.length != QUERY.length + TOKEN_LENGTH) continue
            val query = String(packet.data, 0, packet.length, Charsets.US_ASCII)
            if (!query.startsWith(QUERY)) continue
            val token = query.removePrefix(QUERY)
            if (!token.all { it in '0'..'9' || it in 'a'..'f' || it == '-' }) continue
            val reply = (REPLY + token + prefix).toByteArray()
            socket.send(DatagramPacket(reply, reply.size, packet.socketAddress))
        }
    }

    suspend fun search(
        socket: DatagramSocket,
        subnet: RoomSubnet,
        prefix: String,
        addresses: SendChannel<Inet4Address>,
    ) {
        val target = InetSocketAddress(subnet.broadcast ?: return, ROOM_PORT)
        val token = UUID.randomUUID().toString()
        val query = (QUERY + token).toByteArray()
        val expected = REPLY + token + prefix
        val reply = DatagramPacket(ByteArray(64), 64)
        socket.broadcast = true
        val start = TimeSource.Monotonic.markNow()
        var next = 0L
        while (currentCoroutineContext().isActive) {
            val elapsed = start.elapsedNow().inWholeMilliseconds
            if (elapsed >= 8000) return
            if (elapsed >= next) {
                socket.send(DatagramPacket(query, query.size, target))
                next = elapsed + 1000
            }
            socket.soTimeout = (next - elapsed).toInt()
            reply.length = reply.data.size
            try {
                socket.receive(reply)
            } catch (_: SocketTimeoutException) {
                continue
            }
            val source = reply.address as? Inet4Address ?: continue
            if (reply.port == ROOM_PORT && subnet.isPeer(source) &&
                String(reply.data, 0, reply.length, Charsets.US_ASCII) == expected
            ) {
                // Use the source of a matching response, never an address supplied in its payload.
                addresses.trySend(source)
            }
        }
    }
}
