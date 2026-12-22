package com.niks0n.movieforevening.data.room

import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomConnectorTest {
    private val host = checkNotNull(privateAddress("192.168.10.11"))
    private val stale = checkNotNull(privateAddress("192.168.10.12"))

    @Test fun broadcastUsesTheActualSubnetAndExcludesTheLocalPhone() {
        val subnet = RoomSubnet(host, 23)
        assertEquals(privateAddress("192.168.11.255"), subnet.broadcast)
        assertTrue(subnet.isPeer(checkNotNull(privateAddress("192.168.11.10"))))
        assertFalse(subnet.isPeer(checkNotNull(privateAddress("192.168.9.10"))))
        assertFalse(subnet.isPeer(host))
        assertFalse(subnet.isPeer(checkNotNull(subnet.broadcast)))
        assertEquals(null, RoomSubnet(host, 32).broadcast)
    }

    @Test(timeout = 6000) fun manualRetriesARefusedConnectionWithANewSocket() = runBlocking {
        val sockets = mutableListOf<Socket>()
        withHost { session, endpoint ->
            val connector = RoomConnector(session) { socket, address, timeout ->
                assertEquals(host, address)
                sockets += socket
                if (sockets.size == 1) throw ConnectException("Not ready")
                assertTrue(sockets.first().isClosed)
                socket.connect(endpoint, timeout)
            }
            val (wire, welcome) = connector.manual(host, "123456")
            assertEquals("deck", welcome.kind)
            assertEquals(2, sockets.size)
            wire.close()
        }
    }

    @Test(timeout = 6000) fun discoverySkipsAStaleAddressAndDeduplicatesUpdates() = runBlocking {
        val attempts = mutableListOf<Inet4Address>()
        withHost { session, endpoint ->
            val connector = RoomConnector(session) { socket, address, timeout ->
                attempts += address
                if (address == stale) throw ConnectException()
                socket.connect(endpoint, timeout)
            }
            val candidates = Channel<Inet4Address>(3)
            candidates.send(stale)
            candidates.send(stale)
            candidates.send(host)
            val (wire, welcome) = connector.automatic(candidates, "123456")
            assertEquals("deck", welcome.kind)
            assertEquals(listOf(stale, host), attempts)
            wire.close()
        }
    }

    @Test(timeout = 5000) fun manualStopsAfterARejectedCode() {
        var attempts = 0
        val failure = assertThrows(RoomError::class.java) {
            runBlocking {
                withHost { session, endpoint ->
                    val connector = RoomConnector(session) { socket, _, timeout ->
                        attempts++
                        socket.connect(endpoint, timeout)
                    }
                    connector.manual(host, "123000")
                }
            }
        }
        assertEquals(RoomIssue.REJECTED, failure.issue)
        assertEquals(1, attempts)
    }

    private suspend fun withHost(block: suspend (Session, InetSocketAddress) -> Unit) =
        coroutineScope {
            ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
                server.soTimeout = 3000
                val owner = launch(Dispatchers.IO) {
                    Wire(server.accept()).use { if (it.accept("123456")) it.write(Packet("deck")) }
                }
                Session().use { block(it, InetSocketAddress(server.inetAddress, server.localPort)) }
                owner.join()
            }
        }
}
