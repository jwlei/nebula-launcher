package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StackSwipeTest {

    @Test
    fun itLoopsBothWays() {
        assertEquals(1, StackSwipe.neighbour(shown = 0, count = 3, dx = -5f))
        assertEquals(0, StackSwipe.neighbour(shown = 2, count = 3, dx = -5f))
        assertEquals(2, StackSwipe.neighbour(shown = 0, count = 3, dx = 5f))
    }

    @Test
    fun farOrFastTurnsAndAFlickBackDoesNot() {
        assertTrue(StackSwipe.turns(dx = -60f, velocity = 0f, width = 100, fling = 200))
        assertTrue(StackSwipe.turns(dx = -40f, velocity = 0f, width = 100, fling = 200))
        assertFalse(StackSwipe.turns(dx = -30f, velocity = 0f, width = 100, fling = 200))
        assertTrue(StackSwipe.turns(dx = -10f, velocity = -300f, width = 100, fling = 200))
        assertFalse(StackSwipe.turns(dx = -60f, velocity = 300f, width = 100, fling = 200))
    }
}
