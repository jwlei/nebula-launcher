package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class LensSearchTest {

    @Test
    fun anAnswerStraightBackIsANoAndALaterOneIsNot() {
        assertEquals(true, LensSearch.refused(100))
        assertEquals(false, LensSearch.refused(5_000))
    }
}
