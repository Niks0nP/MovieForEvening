package com.niks0n.movieforevening.data.room

import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RoomProtocolTest {
    @Test(timeout = 6000) fun wrongCodeCannotJoin() {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            Wire(Socket(server.inetAddress, server.localPort)).use { guest ->
                Wire(server.accept()).use { owner ->
                    guest.write(Packet("hello:2", "111111"))
                    assertFalse(owner.accept("222222"))
                    assertEquals("rejected", guest.read().kind)
                }
            }
        }
    }
}
