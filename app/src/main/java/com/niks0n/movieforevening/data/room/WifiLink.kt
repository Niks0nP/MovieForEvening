package com.niks0n.movieforevening.data.room

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.net.Inet4Address
import java.net.InetAddress
import java.nio.ByteBuffer

internal class WifiLink(val network: Network, val address: Inet4Address, prefixLength: Int) {
    val subnet = RoomSubnet(address, prefixLength)
}

internal class RoomSubnet(private val local: Inet4Address, prefixLength: Int) {
    private val mask = if (prefixLength == 0) 0 else -1 shl (32 - prefixLength)
    private val network = ByteBuffer.wrap(local.address).int and mask

    val broadcast: Inet4Address? = if (prefixLength !in 1..30) null else
        InetAddress.getByAddress(ByteBuffer.allocate(4).putInt(network or mask.inv()).array()) as Inet4Address

    fun contains(address: Inet4Address) = (ByteBuffer.wrap(address.address).int and mask) == network

    fun isPeer(address: Inet4Address) = address.isSiteLocalAddress && address != local &&
        address != broadcast && contains(address)
}

// A VPN backed by Wi-Fi reports TRANSPORT_WIFI too. It must not supply the room address.
@Suppress("DEPRECATION")
internal fun ConnectivityManager.roomWifi(target: Inet4Address? = null): WifiLink {
    val active = activeNetwork
    val networks = (listOfNotNull(active) + allNetworks).distinct().filter { network ->
        val caps = getNetworkCapabilities(network) ?: return@filter false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }
    if (networks.isEmpty()) throw RoomError(RoomIssue.SAME_WIFI)
    val links = networks.flatMap { network ->
        getLinkProperties(network)?.linkAddresses.orEmpty().mapNotNull { link ->
            val ip = link.address as? Inet4Address ?: return@mapNotNull null
            if (ip.isSiteLocalAddress) WifiLink(network, ip, link.prefixLength) else null
        }
    }
    return links.firstOrNull { target != null && it.subnet.contains(target) }
        ?: links.firstOrNull() ?: throw RoomError(RoomIssue.NEED_IPV4)
}
