package com.niks0n.movieforevening.data.room

import android.content.Context
import android.net.ConnectivityManager
import android.net.nsd.NsdManager
import android.net.wifi.WifiManager
import android.util.Log
import java.io.IOException
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

internal class WifiRoom(
    private val context: Context,
    nsdProvider: () -> RoomNsd? = { context.getSystemService(NsdManager::class.java)?.let(::RoomNsd) },
) {
    private val nsd by lazy(nsdProvider)
    private val connectivity by lazy { context.getSystemService(ConnectivityManager::class.java) }
    private val random by lazy { SecureRandom() }

    suspend fun host(session: Session, onReady: suspend (Invitation) -> Unit): Wire {
        val wifi = connectivity.roomWifi()
        val code = (100000 + random.nextInt(900000)).toString()
        val server = session.track(ServerSocket())
        try {
            server.reuseAddress = true
            server.bind(InetSocketAddress(wifi.address, ROOM_PORT), 2)
            return withDiscovery(wifi, code, null) {
                onReady(Invitation(code, wifi.address.hostAddress!!))
                accept(session, server, code)
            }
        } finally {
            session.release(server)
        }
    }

    private suspend fun accept(session: Session, server: ServerSocket, code: String): Wire {
        while (true) {
            currentCoroutineContext().ensureActive()
            val socket = session.track(server.accept())
            try {
                socket.soTimeout = 4000
                val wire = Wire(socket)
                if (wire.accept(code)) {
                    socket.soTimeout = 0
                    socket.tcpNoDelay = true
                    socket.keepAlive = true
                    return wire
                }
            } catch (_: IOException) {
                // A disconnected guest must not invalidate the invitation.
            }
            session.release(socket)
        }
    }

    suspend fun connect(session: Session, code: String, ip: String): Pair<Wire, Packet> {
        val connector = RoomConnector(session) { socket, target, timeout ->
            // Android can replace a Network after reconnecting to the same access point.
            val link = connectivity.roomWifi(target)
            try {
                link.network.bindSocket(socket)
                socket.connect(InetSocketAddress(target, ROOM_PORT), timeout)
            } catch (e: IOException) {
                Log.w(TAG, "TCP connection failed: ${e.javaClass.simpleName}")
                throw e
            }
        }
        if (ip.isNotEmpty()) {
            val address = privateAddress(ip) ?: throw RoomError(RoomIssue.CHECK_ADDRESS)
            return connector.manual(address, code)
        }
        val addresses = Channel<Inet4Address>(16)
        try {
            return withDiscovery(connectivity.roomWifi(), code, addresses) {
                connector.automatic(addresses, code)
            }
        } finally {
            addresses.close()
        }
    }

    private suspend fun <T> withDiscovery(
        wifi: WifiLink,
        code: String,
        addresses: Channel<Inet4Address>?,
        action: suspend () -> T,
    ): T = coroutineScope {
        val prefix = "Glyanem-${code.take(2)}-"
        val lock = optional {
            context.applicationContext.getSystemService(WifiManager::class.java)
                .createMulticastLock("Glyanem:room").apply { acquire() }
        }
        val service = optional {
            if (addresses == null) nsd?.advertise(wifi, prefix + random.nextInt(9999))
            else nsd?.search(wifi, prefix, addresses)
        }
        val udp = optional { DatagramSocket(null) }
        val discovery = launch(Dispatchers.IO) {
            if (udp == null) return@launch
            try {
                wifi.network.bindSocket(udp)
                if (addresses == null) {
                    udp.bind(InetSocketAddress(ROOM_PORT))
                    RoomBroadcast.answer(udp, wifi.subnet, prefix)
                } else {
                    delay(600.milliseconds) // Give DNS-SD a chance to resolve without broadcasting.
                    udp.bind(InetSocketAddress(wifi.address, 0))
                    RoomBroadcast.search(udp, wifi.subnet, prefix, addresses)
                }
            } catch (e: IOException) {
                if (!udp.isClosed) Log.w(TAG, "Broadcast unavailable: ${e.javaClass.simpleName}")
            } catch (_: SecurityException) {
                Log.w(TAG, "Broadcast not permitted")
            }
        }
        try {
            action()
        } finally {
            discovery.cancel()
            udp?.close()
            service?.close()
            if (lock != null) runCatching { lock.release() }
        }
    }

    private inline fun <T> optional(start: () -> T): T? = try {
        start()
    } catch (e: Exception) {
        Log.w(TAG, "Discovery option unavailable: ${e.javaClass.simpleName}")
        null
    }

    private companion object { const val TAG = "WifiRoom" }
}
