package com.niks0n.movieforevening.data.room

import java.io.IOException
import java.net.Inet4Address
import java.net.Socket
import java.net.SocketTimeoutException
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

internal const val ROOM_PORT = 41737

/** Retry opening a connection, never replay a hello after the host may have accepted it. */
internal class RoomConnector(
    private val session: Session,
    private val connect: (Socket, Inet4Address, Int) -> Unit,
) {
    suspend fun manual(address: Inet4Address, code: String): Pair<Wire, Packet> {
        repeat(3) { attempt ->
            if (attempt > 0) delay((300L * attempt).milliseconds)
            open(address, 2500)?.let { return join(it, code) }
        }
        throw RoomError(RoomIssue.UNREACHABLE)
    }

    suspend fun automatic(addresses: ReceiveChannel<Inet4Address>, code: String): Pair<Wire, Packet> {
        val start = TimeSource.Monotonic.markNow()
        var deadline = 9000L
        val tried = mutableSetOf<Inet4Address>()
        val retry = ArrayDeque<Inet4Address>()
        var failure = RoomIssue.ROOM_NOT_FOUND
        while (tried.size < 8) {
            val remaining = deadline - start.elapsedNow().inWholeMilliseconds
            if (remaining <= 0) break
            val next = withTimeoutOrNull((if (retry.isEmpty()) remaining else minOf(remaining, 400L)).milliseconds) {
                addresses.receiveCatching().getOrNull()
            }
            val address = if (next != null) {
                if (!tried.add(next)) continue
                next
            } else retry.removeFirstOrNull() ?: break
            val socket = open(address, 2000)
            if (socket == null) {
                if (next != null) retry.addLast(address)
                if (failure == RoomIssue.ROOM_NOT_FOUND) failure = RoomIssue.UNREACHABLE
                continue
            }
            try {
                return join(socket, code)
            } catch (e: RoomError) {
                // Two different rooms can advertise the same two-digit prefix.
                if (e.issue != RoomIssue.REJECTED) throw e
                failure = e.issue
                deadline = minOf(deadline, start.elapsedNow().inWholeMilliseconds + 1500L)
            }
        }
        throw RoomError(failure)
    }

    private suspend fun open(address: Inet4Address, timeout: Int): Socket? {
        currentCoroutineContext().ensureActive()
        val socket = session.track(Socket())
        try {
            connect(socket, address, timeout)
            return socket
        } catch (e: IOException) {
            session.release(socket)
            currentCoroutineContext().ensureActive()
            if (e is RoomError) throw e
            return null
        }
    }

    private fun join(socket: Socket, code: String): Pair<Wire, Packet> {
        try {
            socket.soTimeout = 10000
            socket.tcpNoDelay = true
            socket.keepAlive = true
            val wire = Wire(socket)
            val deck = wire.join(code)
            socket.soTimeout = 0
            return wire to deck
        } catch (e: IOException) {
            session.release(socket)
            throw when (e) {
                is RoomError -> e
                is SocketTimeoutException -> RoomError(RoomIssue.HOST_RESPONSE)
                else -> RoomError(RoomIssue.LOST_CONNECTION)
            }
        }
    }
}
