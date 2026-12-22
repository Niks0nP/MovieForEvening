package com.niks0n.movieforevening.data.room

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import java.io.Closeable
import java.net.Inet4Address
import java.util.concurrent.Executor
import kotlinx.coroutines.channels.SendChannel

private const val TYPE = "_glyanem._tcp"
private const val TAG = "RoomNsd"
private val direct = Executor { it.run() }

/** DNS-SD is optional. Losing a registration must not take down TCP or Wi-Fi discovery. */
internal class RoomNsd(private val nsd: NsdManager) {
    fun advertise(wifi: WifiLink, name: String): Closeable {
        val listener = object : NsdManager.RegistrationListener {
            override fun onRegistrationFailed(info: NsdServiceInfo, error: Int) {
                Log.w(TAG, "Registration failed ($error)")
            }
            override fun onUnregistrationFailed(info: NsdServiceInfo, error: Int) = Unit
            override fun onServiceRegistered(info: NsdServiceInfo) = Unit
            override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
        }
        nsd.registerService(NsdServiceInfo().apply {
            serviceName = name
            serviceType = TYPE
            port = ROOM_PORT
            if (Build.VERSION.SDK_INT >= 33) network = wifi.network
        }, NsdManager.PROTOCOL_DNS_SD, listener)
        return Closeable { runCatching { nsd.unregisterService(listener) } }
    }

    @Suppress("DEPRECATION")
    fun search(wifi: WifiLink, prefix: String, addresses: SendChannel<Inet4Address>): Closeable {
        val subscriptions = mutableMapOf<String, Closeable>()
        var stopped = false
        fun resolved(info: NsdServiceInfo) {
            if (info.port != ROOM_PORT) return
            val hosts = if (Build.VERSION.SDK_INT >= 34) info.hostAddresses else listOfNotNull(info.host)
            hosts.filterIsInstance<Inet4Address>()
                .filter { it.isSiteLocalAddress && it != wifi.address }
                .sortedByDescending { wifi.subnet.contains(it) }
                .forEach { addresses.trySend(it) }
        }
        val listener = object : NsdManager.DiscoveryListener {
            override fun onStartDiscoveryFailed(type: String, error: Int) {
                Log.w(TAG, "Discovery failed ($error)")
            }
            override fun onStopDiscoveryFailed(type: String, error: Int) = Unit
            override fun onDiscoveryStarted(type: String) = Unit
            override fun onDiscoveryStopped(type: String) = Unit
            override fun onServiceLost(info: NsdServiceInfo) {
                synchronized(subscriptions) { subscriptions.remove(info.serviceName) }?.close()
            }
            override fun onServiceFound(info: NsdServiceInfo) {
                if (!info.serviceName.startsWith(prefix)) return
                synchronized(subscriptions) {
                    if (stopped || info.serviceName in subscriptions) return
                    try {
                        if (Build.VERSION.SDK_INT >= 34) {
                            subscriptions[info.serviceName] = watch(info, ::resolved)
                        } else {
                            nsd.resolveService(info, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(info: NsdServiceInfo, error: Int) {
                                    Log.w(TAG, "Resolution failed ($error)")
                                }
                                override fun onServiceResolved(info: NsdServiceInfo) = resolved(info)
                            })
                        }
                    } catch (e: RuntimeException) {
                        Log.w(TAG, "Resolution unavailable: ${e.javaClass.simpleName}")
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, wifi.network, direct, listener)
        } else {
            nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
        return Closeable {
            val active = synchronized(subscriptions) {
                stopped = true
                subscriptions.values.toList().also { subscriptions.clear() }
            }
            runCatching { nsd.stopServiceDiscovery(listener) }
            active.forEach { it.close() }
        }
    }

    @RequiresApi(34)
    private fun watch(info: NsdServiceInfo, resolved: (NsdServiceInfo) -> Unit): Closeable {
        // An IPv6 address may arrive before the IPv4 address the room actually listens on.
        val callback = object : NsdManager.ServiceInfoCallback {
            override fun onServiceInfoCallbackRegistrationFailed(error: Int) {
                Log.w(TAG, "Address subscription failed ($error)")
            }
            override fun onServiceUpdated(info: NsdServiceInfo) = resolved(info)
            override fun onServiceLost() = Unit
            override fun onServiceInfoCallbackUnregistered() = Unit
        }
        nsd.registerServiceInfoCallback(info, direct, callback)
        return Closeable { runCatching { nsd.unregisterServiceInfoCallback(callback) } }
    }
}
