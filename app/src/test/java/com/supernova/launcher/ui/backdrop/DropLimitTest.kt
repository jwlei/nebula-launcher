package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Where no picture of the wallpaper can be kept, the home screen blinks for a
// few, and not at every return to it.
class DropLimitTest {

    private val limit = DropLimit()

    private fun drop(times: Int, of: Int = 7) = repeat(times) { limit.drop(of) }

    @Test
    fun theLastOfAFewInARowIsTheLast() {
        drop(DropLimit.MOST - 1)
        assertFalse(limit.reached(now = 7))
        drop(1)
        assertTrue(limit.reached(now = 7))
        // However often it is asked: a return home, a report of colours.
        assertTrue(limit.reached(now = 7))
    }

    @Test
    fun aTurnAKeptPictureOrOneAskedForStartsAnew() {
        drop(DropLimit.MOST)
        limit.renew()
        assertFalse(limit.reached(now = 7))
        drop(DropLimit.MOST - 1)
        assertFalse(limit.reached(now = 7))
    }

    @Test
    fun anotherWallpaperIsTriedAnew() {
        drop(DropLimit.MOST)
        assertFalse(limit.reached(now = 8))
        drop(1, of = 8)
        assertFalse(limit.reached(now = 8))
        drop(DropLimit.MOST - 1, of = 8)
        assertTrue(limit.reached(now = 8))
    }

    @Test
    fun whereThePhoneDoesNotNameTheWallpaperItHoldsToo() {
        drop(DropLimit.MOST, of = BackdropStore.NO_ID)
        assertTrue(limit.reached(now = BackdropStore.NO_ID))
    }
}
