package com.supernova.launcher.modes

import com.supernova.launcher.modes.BarPieceSync.Seen
import com.supernova.launcher.modes.BarPieceSync.Step
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The freely placed search bar's setting and its piece on the page: the
// setting leads, but for a piece taken off or put back by hand.
class BarPieceSyncTest {
    private val fixed = Seen(wants = false, has = false)
    private val free = Seen(wants = true, has = true)
    private val wanted = Seen(wants = true, has = false)
    private val left = Seen(wants = false, has = true)

    @Test
    fun `agreed, nothing is done`() {
        assertEquals(Step.NONE, BarPieceSync.next(fixed, byHand = null))
        assertEquals(Step.NONE, BarPieceSync.next(free, byHand = null))
        assertEquals(Step.NONE, BarPieceSync.next(free, byHand = false))
    }

    @Test
    fun `the setting set free puts the piece on the page, and set back takes it off`() {
        assertEquals(Step.ADD_PIECE, BarPieceSync.next(wanted, byHand = null))
        assertEquals(Step.REMOVE_PIECE, BarPieceSync.next(left, byHand = null))
    }

    @Test
    fun `the piece removed by hand turns the bar off, and Undo sets it free again`() {
        assertEquals(Step.BAR_OFF, BarPieceSync.next(wanted, byHand = false))
        assertEquals(Step.BAR_FREE, BarPieceSync.next(left, byHand = true))
    }

    // An imported layout, or a screen started over from another: the bar is
    // still set free, and is put back, not turned off.
    @Test
    fun `a layout that came in without the piece gets it`() {
        assertEquals(Step.ADD_PIECE, BarPieceSync.next(wanted, byHand = null))
    }

    // The step lands a state or two later: until the setting has followed
    // it is the same step, not its opposite.
    @Test
    fun `a step still on its way is asked for again, never undone`() {
        assertFalse(BarPieceSync.settled(free, byHand = false))
        assertFalse(BarPieceSync.settled(wanted, byHand = false))
        assertEquals(Step.BAR_OFF, BarPieceSync.next(wanted, byHand = false))
        assertTrue(BarPieceSync.settled(fixed, byHand = false))
    }

    // A removal that never landed leaves the hand's word standing: a
    // setting changed later still leads.
    @Test
    fun `the setting leads where the hand's change is not the one seen`() {
        assertEquals(Step.REMOVE_PIECE, BarPieceSync.next(left, byHand = false))
        assertEquals(Step.ADD_PIECE, BarPieceSync.next(wanted, byHand = true))
    }
}
