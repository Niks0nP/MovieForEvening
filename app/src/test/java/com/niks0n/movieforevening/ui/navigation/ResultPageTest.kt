package com.niks0n.movieforevening.ui.navigation

import com.niks0n.movieforevening.testing.testCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class ResultPageTest {
    @Test fun onlyAMutualPickCelebrates() {
        val movie = testCatalog.movies.first()
        assertEquals(Page.MATCH, resultPage(solo = false, pick = movie))
        assertEquals(Page.RESULT, resultPage(solo = true, pick = movie))
        assertEquals(Page.RECAP, resultPage(solo = false, pick = null))
        assertEquals(Page.RECAP, resultPage(solo = true, pick = null))
    }
}
