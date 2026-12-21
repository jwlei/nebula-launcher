package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// When the best app match becomes the search window's top hit.
class SearchTopHitTest {

    @Test
    fun aFewLettersTheNameStartsWith() {
        assertTrue(SearchTopHit.takes("Calendar", "cal"))
        assertTrue(SearchTopHit.takes("Música", "musi"))
    }

    @Test
    fun notForAShorterQuery() = assertFalse(SearchTopHit.takes("Calendar", "ca"))

    @Test
    fun notForANameThatOnlyHoldsIt() = assertFalse(SearchTopHit.takes("Google Calendar", "cal"))
}
