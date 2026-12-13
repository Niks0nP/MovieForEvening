package com.niks0n.movieforevening.data.room

import com.niks0n.movieforevening.data.catalog.MoviePool
import com.niks0n.movieforevening.model.MovieBatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Owns the Wi-Fi handshake and delivers events to the caller on the main thread. */
internal class RoomRepository(private val wifi: WifiRoom) {
    suspend fun join(
        session: Session,
        code: String,
        address: String,
        update: (RoomUpdate) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val (wire, welcome) = wifi.connect(session, code, address)
        play(session, wire, welcome.batch(), welcome.demo, null, update)
    }

    suspend fun host(
        session: Session,
        pool: MoviePool,
        batch: MovieBatch,
        update: (RoomUpdate) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val wire = wifi.host(session) { invitation ->
            withContext(Dispatchers.Main) { update(RoomUpdate.Waiting(invitation)) }
        }
        wire.write(Packet.deck(batch, pool.demo))
        play(session, wire, batch, pool.demo, pool, update)
    }

    private suspend fun play(
        session: Session,
        wire: Wire,
        batch: MovieBatch,
        demo: Boolean,
        pool: MoviePool?,
        update: (RoomUpdate) -> Unit,
    ) {
        withContext(Dispatchers.Main) { update(RoomUpdate.Started(batch, demo)) }
        session.play(wire, batch, pool) { event ->
            withContext(Dispatchers.Main) { update(event) }
        }
    }
}
