package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// When a scrollbar that hides until it is used is in sight.
class ScrollbarRestTest {

    private val used = 5_000L
    private val gone = used + ScrollbarRest.LINGER_MS

    private fun inSight(now: Long, hides: Boolean = true, held: Boolean = false, lastUse: Long? = used) =
        ScrollbarRest.inSight(hides, held, lastUse, now)

    @Test
    fun `a bar that does not hide is always in sight`() {
        assertTrue(inSight(now = 0, hides = false, lastUse = null))
        assertTrue(inSight(now = gone + 1, hides = false))
    }

    @Test
    fun `one that hides is out of sight until it is used`() {
        assertFalse(inSight(now = 0, lastUse = null))
        assertTrue(inSight(now = used))
    }

    @Test
    fun `it stays a while after the last use, then goes`() {
        assertTrue(inSight(now = gone - 1))
        assertFalse(inSight(now = gone))
    }

    @Test
    fun `a finger on the thumb keeps it in sight, however long it rests there`() {
        assertTrue(inSight(now = gone + 60_000, held = true))
        assertTrue(inSight(now = 0, held = true, lastUse = null))
    }

    @Test
    fun `the time left counts from the last use and is never below none`() {
        assertEquals(ScrollbarRest.LINGER_MS, ScrollbarRest.msLeft(used, now = used))
        assertEquals(400L, ScrollbarRest.msLeft(used, now = gone - 400))
        assertEquals(0L, ScrollbarRest.msLeft(used, now = gone + 1))
        assertEquals(0L, ScrollbarRest.msLeft(null, now = 0))
    }
}
