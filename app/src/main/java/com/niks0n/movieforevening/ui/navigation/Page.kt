package com.niks0n.movieforevening.ui.navigation

import com.niks0n.movieforevening.model.Movie

internal enum class Page {
    HOME, CATALOG, HISTORY, FILTERS, EXTRA_FILTERS, MOODS, JOIN, LOADING,
    WAITING, DECK, FINISHING, RESULT, MATCH, RECAP, ERROR,
}

internal fun resultPage(solo: Boolean, pick: Movie?) =
    when {
        pick == null -> Page.RECAP
        solo -> Page.RESULT
        else -> Page.MATCH
    }
