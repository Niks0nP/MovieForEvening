package com.niks0n.movieforevening

import org.junit.Assert.assertEquals
import org.junit.Test

class ResultPageTest {
    @Test fun onlyAMutualPickCelebrates() {
        val movie = SampleCatalog.movies.first()
        assertEquals(Page.MATCH, resultPage(solo = false, pick = movie))
        assertEquals(Page.RESULT, resultPage(solo = true, pick = movie))
        assertEquals(Page.RESULT, resultPage(solo = false, pick = null))
        assertEquals(Page.RESULT, resultPage(solo = true, pick = null))
    }
}
