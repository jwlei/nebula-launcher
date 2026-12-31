package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// How the Wide card shape of the long-press menu lies across the screen: here
// one 360 wide, with a card of 312 that may come 8 from its edges.
class MenuCardTest {

    private val room = 8..40

    private fun left(target: Float, inset: Float? = 36f) = MenuCard.left(312, target, inset, room)

    @Test
    fun itFillsAPhoneAndStopsOnATablet() {
        assertEquals(312, MenuCard.width(360, density = 1f))
        assertEquals(400, MenuCard.width(800, density = 1f))
    }

    @Test
    fun itLiesInTheMiddle() {
        assertEquals(24, left(target = 180f))
        assertEquals(24, left(target = 100f))
    }

    @Test
    fun itMovesAsideForItsArrowToReachAnIconAtTheEdge() {
        assertEquals(19, left(target = 55f))
        assertEquals(29, left(target = 305f))
        assertEquals("never off the screen", 8, left(target = 20f))
    }

    @Test
    fun withoutAnArrowItStaysInTheMiddle() = assertEquals(24, left(target = 20f, inset = null))
}
