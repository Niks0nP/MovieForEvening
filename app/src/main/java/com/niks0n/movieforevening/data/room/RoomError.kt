package com.niks0n.movieforevening.data.room

import java.io.IOException

internal enum class RoomIssue {
    DECK,
    MESSAGE_FORMAT,
    ROOM_DATA,
    REJECTED,
    UPGRADE,
    UNKNOWN_MOVIE,
    HOST_RESPONSE,
    GUEST_COMMAND,
    LOST_CONNECTION,
    SAME_WIFI,
    NEED_IPV4,
    CHECK_ADDRESS,
    ROOM_NOT_FOUND,
    UNREACHABLE,
}

internal class RoomError(val issue: RoomIssue) : IOException(issue.name)
