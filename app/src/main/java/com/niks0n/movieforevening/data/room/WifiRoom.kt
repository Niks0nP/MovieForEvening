package com.niks0n.movieforevening.data.room

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import kotlin.coroutines.resume
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

@Suppress("DEPRECATION")
internal class WifiRoom(context: Context) {
    private val connectivity by lazy { context.getSystemService(ConnectivityManager::class.java) }
    private val nsd by lazy { context.getSystemService(NsdManager::class.java) }
    private val random by lazy { SecureRandom() }

    private fun wifi(): Pair<Network, Inet4Address> {
        val wifi = connectivity.allNetworks.firstOrNull {
            connectivity.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        } ?: throw RoomError(RoomIssue.SAME_WIFI)
        val address = connectivity.getLinkProperties(wifi)?.linkAddresses?.map { it.address }
            ?.filterIsInstance<Inet4Address>()?.firstOrNull { it.isSiteLocalAddress }
            ?: throw RoomError(RoomIssue.NEED_IPV4)
        return wifi to address
    }

    suspend fun host(session: Session, onReady: suspend (Invitation) -> Unit): Wire {
        val (_, address) = wifi()
        val code = (100000 + random.nextInt(900000)).toString()
        val server = session.track(ServerSocket())
        server.reuseAddress = true
        server.bind(InetSocketAddress(address, PORT), 2)
        val registration = object : NsdManager.RegistrationListener {
            override fun onRegistrationFailed(info: NsdServiceInfo, error: Int) = Unit
            override fun onUnregistrationFailed(info: NsdServiceInfo, error: Int) = Unit
            override fun onServiceRegistered(info: NsdServiceInfo) = Unit
            override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
        }
        // Only a prefix is advertised. Manual IP entry also works on routers without mDNS.
        runCatching {
            nsd.registerService(NsdServiceInfo().apply {
                serviceName = prefix(code) + random.nextInt(9999)
                serviceType = TYPE
                port = PORT
            }, NsdManager.PROTOCOL_DNS_SD, registration)
        }
        try {
            onReady(Invitation(code, address.hostAddress!!))
            while (true) {
                currentCoroutineContext().ensureActive()
                val socket = session.track(server.accept())
                socket.soTimeout = 4000
                val wire = runCatching {
                    val peer = Wire(socket)
                    if (peer.accept(code)) peer else null
                }.getOrNull()
                if (wire != null) {
                    socket.soTimeout = 0
                    socket.tcpNoDelay = true
                    socket.keepAlive = true
                    return wire
                }
                socket.close()
            }
        } finally {
            runCatching { nsd.unregisterService(registration) }
            server.close()
        }
    }

    suspend fun connect(session: Session, code: String, ip: String): Pair<Wire, Packet> {
        val (network, _) = wifi()
        val target = if (ip.isNotEmpty()) {
            privateAddress(ip) ?: throw RoomError(RoomIssue.CHECK_ADDRESS)
        } else {
            withTimeoutOrNull(7500.milliseconds) { discover(code) }
                ?: throw RoomError(RoomIssue.ROOM_NOT_FOUND)
        }
        val socket = session.track(Socket())
        network.bindSocket(socket)
        socket.connect(InetSocketAddress(target, PORT), 5000)
        socket.soTimeout = 10000
        socket.tcpNoDelay = true
        socket.keepAlive = true
        val wire = Wire(socket)
        val deck = wire.join(code)
        socket.soTimeout = 0
        return wire to deck
    }

    private suspend fun discover(code: String): Inet4Address? = suspendCancellableCoroutine { result ->
        val listener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(type: String, error: Int) {
                if (result.isActive) result.resume(null)
            }
            override fun onStopDiscoveryFailed(type: String, error: Int) = Unit
            override fun onDiscoveryStarted(type: String) = Unit
            override fun onDiscoveryStopped(type: String) = Unit
            override fun onServiceLost(info: NsdServiceInfo) = Unit
            override fun onServiceFound(info: NsdServiceInfo) {
                if (!info.serviceName.startsWith(prefix(code)) || !result.isActive) return
                val discovery = this
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, error: Int) = Unit
                    override fun onServiceResolved(info: NsdServiceInfo) {
                        val addresses = if (Build.VERSION.SDK_INT >= 34) info.hostAddresses else listOfNotNull(info.host)
                        val ip = addresses.filterIsInstance<Inet4Address>().firstOrNull { it.isSiteLocalAddress }
                        if (result.isActive && ip != null && info.port == PORT) {
                            runCatching { nsd.stopServiceDiscovery(discovery) }
                            result.resume(ip)
                        }
                    }
                })
            }
        }
        nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        result.invokeOnCancellation { runCatching { nsd.stopServiceDiscovery(listener) } }
    }

    private companion object {
        const val PORT = 41737
        const val TYPE = "_glyanem._tcp."
        fun prefix(code: String) = "Glyanem-${code.take(2)}-"
    }
}
