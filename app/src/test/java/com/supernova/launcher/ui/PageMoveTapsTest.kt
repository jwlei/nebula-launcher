package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageMoveTapsTest {

    private var now = 10_000L
    private val taps = PageMoveTaps { now }

    // A tap whose move the previews then show.
    private fun tap(from: Int, to: Int, pageCount: Int = 4): Pair<Int, Int>? =
        taps.moveFor(from, to, pageCount).also {
            taps.done(moved = true)
            now += 200
        }

    @Test
    fun theSameArrowAgainMovesThePageOnRatherThanBack() {
        assertEquals(0 to 1, tap(0, 1))
        assertEquals(1 to 2, tap(0, 1))
        assertEquals(2 to 3, tap(0, 1))
    }

    @Test
    fun theOtherWayToo() {
        assertEquals(3 to 2, tap(3, 2))
        assertEquals(2 to 1, tap(3, 2))
    }

    @Test
    fun aPageAtTheEndStaysThere() {
        assertEquals(2 to 3, tap(2, 3))
        assertNull(tap(2, 3))
        assertNull(tap(2, 3))
    }

    @Test
    fun afterAPauseTheArrowIsThePagesAboveIt() {
        tap(0, 1)
        now += PageMoveTaps.AGAIN_MS
        assertEquals(0 to 1, tap(0, 1))
    }

    @Test
    fun anotherArrowMovesItsOwnPage() {
        tap(0, 1)
        assertEquals(1 to 0, tap(1, 0))
        assertEquals(0 to 1, tap(0, 1))
    }

    @Test
    fun aPageMoreOrLessMakesTheArrowAnothers() {
        tap(0, 1, pageCount = 4)
        assertEquals(0 to 1, tap(0, 1, pageCount = 3))
    }

    // A page dragged by hand to its place, which the previews then show.
    private fun drag(from: Int, to: Int): Pair<Int, Int>? =
        taps.moveFor(from, to, 4, dragged = true).also { taps.done(moved = true) }

    @Test
    fun aDragMovesThePageHeldWhateverTheArrowsDid() {
        tap(0, 1)
        assertEquals(0 to 1, drag(0, 1))
        assertEquals(0 to 3, drag(0, 3))
    }

    @Test
    fun anArrowRightAfterADragMovesItsOwnPage() {
        drag(0, 1)
        assertEquals(0 to 1, tap(0, 1))
    }

    @Test
    fun nothingIsDroppedUntilTheLastMoveShows() {
        taps.moveFor(0, 1, 4)
        assertNull(taps.moveFor(2, 0, 4, dragged = true))
    }

    @Test
    fun nothingMovesUntilTheLastMoveShows() {
        taps.moveFor(0, 1, 4)
        assertTrue(taps.underWay)
        assertNull(taps.moveFor(0, 1, 4))
        assertNull(taps.moveFor(2, 3, 4))
    }

    @Test
    fun aMoveThatCameToNothingIsAskedAgain() {
        taps.moveFor(0, 1, 4)
        taps.done(moved = false)
        assertEquals(0 to 1, taps.moveFor(0, 1, 4))
    }
}
