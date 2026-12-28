package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// When the favorites row at the bottom goes and comes back.
class FootRestTest {

    private fun away(offset: Int, was: Boolean, spare: Int = 2000) = FootRest(offset, spare).away(was, SLOP)

    @Test
    fun `it goes once the list has left its start, and comes back only there`() {
        assertFalse(away(0, was = false))
        assertTrue(away(SLOP + 1, was = false))
        assertTrue("on the way back", away(1, was = true))
        assertFalse(away(0, was = true))
    }

    @Test
    fun `a list that only gives a little neither takes it away nor brings it back`() {
        for (was in listOf(true, false)) assertEquals(was, away(SLOP, was))
    }

    // Away it would give the list its room, which then has nothing to scroll:
    // back at the start, the row would come again, and so on.
    @Test
    fun `it stays over a list that fits without it`() {
        assertFalse(away(100, was = false, spare = 0))
        assertFalse(away(100, was = false, spare = -80))
        assertFalse("as good as fits", away(100, was = false, spare = SLOP))
    }

    @Test
    fun `gone, a list a little too long doesn't bring it back before its start`() {
        assertTrue(away(20, was = true, spare = 20))
        assertTrue(away(5, was = true, spare = 0))
    }

    private companion object {
        const val SLOP = 10
    }
}
