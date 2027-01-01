package com.jwlei.nebula.ui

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
    fun theOneShowingIsFollowedToItsNewPlace() {
        assertEquals(0, StackSwipe.followed(listOf("a", "b", "c"), listOf("b", "c", "a"), shown = 1))
        // One added, one taken out, or nothing moved: no new order.
        assertEquals(null, StackSwipe.followed(listOf("a", "b"), listOf("b", "a", "c"), shown = 1))
        assertEquals(null, StackSwipe.followed(listOf("a", "b"), listOf("b"), shown = 1))
        assertEquals(null, StackSwipe.followed(listOf("a", "b"), listOf("a", "b"), shown = 1))
        assertEquals(null, StackSwipe.followed(emptyList<String>(), listOf("a", "b"), shown = 0))
    }

    @Test
    fun farOrFastTurnsAndAFlickBackDoesNot() {
        assertTrue(StackSwipe.turns(dx = -60f, velocity = 0f, setOut = -1f, width = 100, fling = 200))
        assertTrue(StackSwipe.turns(dx = -40f, velocity = 0f, setOut = -1f, width = 100, fling = 200))
        assertFalse(StackSwipe.turns(dx = -30f, velocity = 0f, setOut = -1f, width = 100, fling = 200))
        assertTrue(StackSwipe.turns(dx = -10f, velocity = -300f, setOut = -1f, width = 100, fling = 200))
        assertFalse(StackSwipe.turns(dx = -60f, velocity = 300f, setOut = -1f, width = 100, fling = 200))
    }

    @Test
    fun broughtBackPastItsStartItStaysUnlessItWentFar() {
        for (setOut in listOf(-1f, 1f)) {
            val back = -setOut
            fun turns(dx: Float, velocity: Float) =
                StackSwipe.turns(back * dx, back * velocity, setOut, width = 100, fling = 200)
            assertFalse(turns(dx = 10f, velocity = 300f))
            assertFalse(turns(dx = 10f, velocity = 0f))
            assertTrue(turns(dx = 40f, velocity = 300f))
        }
    }
}
