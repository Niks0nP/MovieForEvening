package com.niks0n.movieforevening.ui.text

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.data.room.RoomIssue

// Keep view-model errors independent of the language in which they occurred.
internal data class UserMessage(@param:StringRes @get:StringRes val text: Int, val number: Int? = null)

@Composable
internal fun UserMessage.localized(): String =
    if (number == null) stringResource(text) else stringResource(text, number)

internal fun CatalogIssue.message(status: Int? = null): UserMessage = when (this) {
    CatalogIssue.EMPTY -> UserMessage(R.string.error_empty)
    CatalogIssue.REENTER_KEY -> UserMessage(R.string.error_reenter_key)
    CatalogIssue.OFFLINE -> UserMessage(R.string.error_offline)
    CatalogIssue.INVALID_KEY -> UserMessage(R.string.error_invalid_key)
    CatalogIssue.QUOTA -> UserMessage(R.string.error_quota)
    CatalogIssue.HTTP -> if (status != null && status in 100..599) {
        UserMessage(R.string.error_http, status)
    } else {
        UserMessage(R.string.error_load)
    }
    CatalogIssue.CATALOG_RESPONSE -> UserMessage(R.string.error_catalog_response)
    CatalogIssue.LOAD -> UserMessage(R.string.error_load)
}

internal fun RoomIssue.message() = UserMessage(
    when (this) {
        RoomIssue.DECK -> R.string.error_deck
        RoomIssue.MESSAGE_FORMAT -> R.string.error_message_format
        RoomIssue.ROOM_DATA -> R.string.error_room_data
        RoomIssue.REJECTED -> R.string.error_rejected
        RoomIssue.UPGRADE -> R.string.error_upgrade
        RoomIssue.UNKNOWN_MOVIE -> R.string.error_unknown_movie
        RoomIssue.HOST_RESPONSE -> R.string.error_host_response
        RoomIssue.GUEST_COMMAND -> R.string.error_guest_command
        RoomIssue.LOST_CONNECTION -> R.string.error_lost_connection
        RoomIssue.SAME_WIFI -> R.string.error_same_wifi
        RoomIssue.NEED_IPV4 -> R.string.error_need_ipv4
        RoomIssue.CHECK_ADDRESS -> R.string.error_check_address
        RoomIssue.ROOM_NOT_FOUND -> R.string.error_room_not_found
    }
)
