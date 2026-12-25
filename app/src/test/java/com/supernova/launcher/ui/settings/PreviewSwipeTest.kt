package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.settings.PreviewSwipe.Way
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// A swipe up or down on a page's preview: one to a touch, and none for a tap
// or a sideways one.
class PreviewSwipeTest {
    private val swipe = PreviewSwipe(slop = 10).apply { down(100f, 100f) }

    @Test
    fun `up and down are told once the finger has gone that far`() {
        assertNull(swipe.moved(100f, 92f))
        assertEquals(Way.UP, swipe.moved(103f, 85f))

        swipe.down(100f, 20f)
        assertEquals(Way.DOWN, swipe.moved(98f, 60f))
    }

    // Back down again without lifting, it stays folded.
    @Test
    fun `a touch is one swipe`() {
        swipe.moved(100f, 60f)
        assertNull(swipe.moved(100f, 180f))
    }

    @Test
    fun `a tap is a touch that went nowhere`() {
        swipe.moved(104f, 97f)
        assertTrue(swipe.still)

        swipe.moved(140f, 105f)
        assertFalse(swipe.still)
        swipe.moved(100f, 100f)
        assertFalse(swipe.still)
    }

    @Test
    fun `a touch that began sideways stays so`() {
        assertNull(swipe.moved(140f, 105f))
        assertNull(swipe.moved(140f, 200f))
    }
}
