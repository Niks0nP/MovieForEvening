package com.niks0n.movieforevening.ui.text

import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.catalog.CatalogIssue
import com.niks0n.movieforevening.data.room.RoomIssue
import org.junit.Assert.assertEquals
import org.junit.Test

class UserMessageTest {
    @Test fun invalidHttpStatusFallsBackToGenericMessage() {
        assertEquals(UserMessage(R.string.error_load), CatalogIssue.HTTP.message(null))
        assertEquals(UserMessage(R.string.error_load), CatalogIssue.HTTP.message(600))
        assertEquals(UserMessage(R.string.error_http, 503), CatalogIssue.HTTP.message(503))
    }

    @Test fun roomAndCatalogUseIndependentErrorMessages() {
        assertEquals(UserMessage(R.string.error_offline), CatalogIssue.OFFLINE.message())
        assertEquals(UserMessage(R.string.error_lost_connection), RoomIssue.LOST_CONNECTION.message())
    }
}
