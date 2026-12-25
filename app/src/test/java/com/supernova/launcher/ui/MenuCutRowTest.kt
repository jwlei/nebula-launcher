package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class MenuCutRowTest {

    // Ten rows of 100 with 20 over the first and under the last.
    private val rows = List(10) { 20 + it * 100..120 + it * 100 }
    private val content = 1040

    private fun height(room: Int, scrolled: Int = 0, least: Int = 150) =
        MenuCutRow.height(rows, content, room, scrolled, least)

    @Test
    fun aMenuThatFitsIsNeverShortened() {
        assertEquals(1040, height(room = 1040))
        assertEquals(1500, height(room = 1500))
    }

    @Test
    fun aMenuTooTallEndsHalfwayThroughARow() {
        // Right after the fifth row, and well into the sixth: the fifth's and the sixth's middle.
        assertEquals(470, height(room = 520))
        assertEquals(570, height(room = 600))
        assertEquals(570, height(room = 570))
    }

    @Test
    fun itGivesUpLessThanARow() {
        for (room in 170..1039) {
            val height = height(room)
            assertEquals(true, height in room - 99..room, "$height of $room")
        }
    }

    // Only its padding is past the edge: the last row is cut instead.
    @Test
    fun onlyThePaddingHiddenCutsTheLastRow() {
        assertEquals(970, height(room = 1030))
    }

    @Test
    fun withRoomForNoMoreThanARowItKeepsItsRoom() {
        assertEquals(160, height(room = 160))
    }

    // A fold opened in a menu that was scrolled: halfway through a row there.
    @Test
    fun scrolledItCountsFromWhereItStands() {
        assertEquals(540, height(room = 600, scrolled = 30))
    }

    // At its end nothing is below, also when rows went and it stands past it.
    @Test
    fun atItsEndItKeepsItsRoom() {
        assertEquals(600, height(room = 600, scrolled = 440))
        assertEquals(600, height(room = 600, scrolled = 900))
    }

    // Shorter, it still ends at the icon it opened over, or starts under it.
    @Test
    fun theShorterMenuStaysByItsIcon() {
        val usable = 100..1100
        val low = 800..900
        val above = MenuSide.of(low, usable, content, gap = 4, minRoom = 200)
        val cut = height(above.room)
        assertEquals(low.first - 4, MenuSide.top(above, low, usable, cut, gap = 4) + cut)
        val high = 200..300
        val below = MenuSide.of(high, usable, content, gap = 4, minRoom = 200)
        assertEquals(high.last + 4, MenuSide.top(below, high, usable, height(below.room), gap = 4))
    }
}
