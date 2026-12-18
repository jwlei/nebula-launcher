package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MenuSideTest {

    private val gap = 4
    private val minRoom = 200

    // A phone in portrait: the status bar's 100 and the navigation bar's 100 off 2000.
    private val tall = 100..1900

    // In landscape: 1000 tall.
    private val short = 60..1000

    @Test
    fun aMenuThatFitsBelowOpensBelow() {
        val slot = MenuSide.of(500..700, tall, 600, gap, minRoom)
        assertFalse(slot.above)
        assertEquals(704, MenuSide.top(slot, 500..700, tall, 600, gap))
    }

    @Test
    fun anIconLowOnTheScreenOpensAboveAndStaysUnderTheStatusBar() {
        val slot = MenuSide.of(1600..1800, tall, 1500, gap, minRoom)
        assertTrue(slot.above)
        assertFalse(slot.covers)
        assertEquals(1496, slot.room)
        val top = MenuSide.top(slot, 1600..1800, tall, minOf(1500, slot.room), gap)
        assertTrue(top >= tall.first)
    }

    @Test
    fun tooTallForEitherSideItScrollsOnTheRoomierSideInsteadOfCoveringTheIcon() {
        val slot = MenuSide.of(400..600, short, 800, gap, minRoom)
        assertFalse(slot.covers)
        assertFalse(slot.above)
        assertEquals(396, slot.room)
        assertEquals(604, MenuSide.top(slot, 400..600, short, slot.room, gap))
    }

    @Test
    fun anAnchorFillingTheScreenIsCoveredFromTheTop() {
        val slot = MenuSide.of(80..990, short, 500, gap, minRoom)
        assertTrue(slot.covers)
        assertEquals(short.first, MenuSide.top(slot, 80..990, short, 500, gap))
    }

    @Test
    fun aFoldGrowsOnlyAsFarAsItsSideHasRoom() {
        val below = MenuSide.of(500..700, tall, 600, gap, minRoom)
        assertEquals(1900 - 704, MenuSide.growRoom(below, 704, 600, tall))
        val above = MenuSide.of(1600..1800, tall, 600, gap, minRoom)
        val top = MenuSide.top(above, 1600..1800, tall, 600, gap)
        assertEquals(1596 - 100, MenuSide.growRoom(above, top, 600, tall))
    }
}
