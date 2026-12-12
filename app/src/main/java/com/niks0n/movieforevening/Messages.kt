package com.niks0n.movieforevening

import androidx.annotation.StringRes

// Keep view-model errors independent of the language in which they occurred.
internal data class Message(@StringRes val text: Int, val number: Int? = null)

// Only stable failure codes cross the network. Resource IDs are specific to an APK.
internal enum class CatalogIssue(@StringRes val text: Int) {
    EMPTY(R.string.error_empty),
    REENTER_KEY(R.string.error_reenter_key),
    OFFLINE(R.string.error_offline),
    INVALID_KEY(R.string.error_invalid_key),
    QUOTA(R.string.error_quota),
    HTTP(R.string.error_http),
    CATALOG_RESPONSE(R.string.error_catalog_response),
    LOAD(R.string.error_load);

    fun message(status: Int? = null): Message = when {
        this != HTTP -> Message(text)
        status != null && status in 100..599 -> Message(text, status)
        else -> Message(R.string.error_load)
    }
}

internal class CatalogError(val issue: CatalogIssue, val status: Int? = null) : Exception(issue.name)
