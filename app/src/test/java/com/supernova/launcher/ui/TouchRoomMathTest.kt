package com.supernova.launcher.ui

import com.supernova.launcher.ui.TouchRoomMath.Box
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

// A small button's touch area grows towards the least size, but never past
// the room's edge nor past the midpoint to another target.
class TouchRoomMathTest {

    private val room = Box(0, 0, 200, 100)

    private fun overlap(a: Box, b: Box): Boolean {
        val across = a.left < b.right && b.left < a.right
        val down = a.top < b.bottom && b.top < a.bottom
        return across && down
    }

    @Test
    fun aLoneButtonGrowsToTheLeastSizeOnEverySide() {
        val grown = TouchRoomMath.grow(listOf(Box(80, 30, 120, 70)), emptyList(), room, LEAST)
        assertEquals(listOf(Box(76, 26, 124, 74)), grown)
    }

    @Test
    fun aButtonAlreadyBigEnoughStaysAsItIs() {
        val big = Box(10, 10, 70, 70)
        assertEquals(listOf(big), TouchRoomMath.grow(listOf(big), emptyList(), room, LEAST))
    }

    @Test
    fun theRoomsEdgeStopsIt() {
        val grown = TouchRoomMath.grow(listOf(Box(0, 30, 40, 70)), emptyList(), room, LEAST)
        assertEquals(listOf(Box(0, 26, 44, 74)), grown)
    }

    @Test
    fun twoButtonsCloseTogetherEachTakeHalfTheGap() {
        val left = Box(40, 32, 76, 68)
        val right = Box(78, 32, 114, 68)
        val grown = TouchRoomMath.grow(listOf(left, right), emptyList(), room, LEAST)
        assertEquals(Box(34, 26, 77, 74), grown[0])
        assertEquals(Box(77, 26, 120, 74), grown[1])
        assertFalse(overlap(grown[0], grown[1]))
    }

    @Test
    fun buttonsThatTouchDoNotGrowTowardsEachOther() {
        val prev = Box(60, 30, 100, 70)
        val play = Box(100, 28, 144, 72)
        val grown = TouchRoomMath.grow(listOf(prev, play), emptyList(), room, LEAST)
        assertEquals(Box(56, 26, 100, 74), grown[0])
        assertEquals(Box(100, 26, 146, 74), grown[1])
    }

    @Test
    fun anotherViewHoldsItBackWithoutGrowingItself() {
        val stepper = Box(0, 30, 40, 70)
        val bar = Box(44, 35, 160, 65)
        val grown = TouchRoomMath.grow(listOf(stepper), listOf(bar), room, LEAST)
        assertEquals(listOf(Box(0, 26, 42, 74)), grown)
    }

    @Test
    fun diagonalNeighboursKeepApartAlongTheWiderGap() {
        val first = Box(0, 0, 40, 40)
        val second = Box(42, 46, 82, 86)
        val grown = TouchRoomMath.grow(listOf(first, second), emptyList(), room, LEAST)
        assertFalse(overlap(grown[0], grown[1]))
        assertEquals(Box(0, 0, 44, 43), grown[0])
        assertEquals(Box(38, 43, 86, 90), grown[1])
    }

    private companion object {
        const val LEAST = 48
    }
}
