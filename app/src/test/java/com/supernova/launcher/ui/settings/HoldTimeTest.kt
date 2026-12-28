package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

// How long a stepped or held row is kept in its place.
class HoldTimeTest {
    private val time = HoldTime()

    private fun frame(at: Long, held: Boolean = false, moving: Boolean = false) = time.frame(at, held, moving)

    // The preview's whole opening can fall in one frame, long after the tap.
    @Test
    fun aSlowFrameIsKeptHoweverLate() {
        time.taken(0)
        assertEquals(true, frame(900, moving = true))
        assertEquals(true, frame(2500))
        assertEquals(true, frame(3000))
        assertEquals(false, frame(3200))
    }

    @Test
    fun aRowSteppedWithThePreviewOpenIsKeptForTheChangeAfterIt() {
        time.taken(0)
        assertEquals(true, frame(16))
        assertEquals(true, frame(600))
        assertEquals(false, frame(700))
    }

    @Test
    fun aHeldBarIsKeptUntilItIsLetGo() {
        time.taken(0)
        assertEquals(true, frame(5000, held = true))
        assertEquals(true, frame(5500))
        assertEquals(false, frame(6000))
    }
}
