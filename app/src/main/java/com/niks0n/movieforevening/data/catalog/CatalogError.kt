package com.niks0n.movieforevening.data.catalog

// Stable issue names are sent to the other phone for local translation.
internal enum class CatalogIssue {
    EMPTY,
    OFFLINE,
    QUOTA,
    HTTP,
    CATALOG_RESPONSE,
    LOAD,
}

internal class CatalogError(val issue: CatalogIssue, val status: Int? = null) : Exception(issue.name)
