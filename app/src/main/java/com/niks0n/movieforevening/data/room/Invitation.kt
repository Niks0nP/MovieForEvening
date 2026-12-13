package com.niks0n.movieforevening.data.room

import java.net.Inet4Address
import java.net.InetAddress

internal data class Invitation(val code: String, val address: String)

internal fun privateAddress(value: String): Inet4Address? {
    val octets = value.split('.')
    if (octets.size != 4 || octets.any { it.length !in 1..3 || it.toIntOrNull() !in 0..255 }) return null
    return (InetAddress.getByAddress(octets.map { it.toInt().toByte() }.toByteArray()) as? Inet4Address)
        ?.takeIf { it.isSiteLocalAddress }
}
