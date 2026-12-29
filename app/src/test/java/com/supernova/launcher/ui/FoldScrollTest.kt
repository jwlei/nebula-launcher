package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class FoldScrollTest {

    // Rows of 100 in a menu that shows 1000 of them, its scroll hint 30 of that.
    private fun to(fold: IntRange, rows: Int, from: Int = 0, edge: Int = 30) =
        FoldScroll.to(from, fold, room = 1000, rows = rows, edge = edge)

    @Test
    fun aMenuThatGrewToHoldTheRowsStaysWhereItIs() {
        assertEquals(0, to(fold = 500..900, rows = 1000))
        assertEquals(0, to(fold = 500..700, rows = 800))
    }

    @Test
    fun rowsInSightAlreadyDoNotMoveIt() {
        assertEquals(0, to(fold = 100..500, rows = 1400))
        assertEquals(200, to(fold = 300..900, rows = 1600, from = 200))
    }

    // More shortcuts, the menu's last row, in a menu as tall as it can be.
    @Test
    fun rowsPastTheEndComeIntoSight() {
        assertEquals(700, to(fold = 900..1700, rows = 1700))
    }

    // Add to, with more of the menu under it: past the hint as well.
    @Test
    fun itGoesNoFurtherThanTheLastRowOpened() {
        assertEquals(230, to(fold = 800..1200, rows = 1700))
    }

    // The row tapped stays, clear of the hint over it.
    @Test
    fun withTooManyRowsTheOneTappedStaysAtTheTop() {
        assertEquals(870, to(fold = 900..2400, rows = 2400))
        assertEquals(0, to(fold = 10..2000, rows = 2400))
    }

    // Closed again, the fold is the tapped row alone, and the hint is let be.
    @Test
    fun closedTheMenuIsBackWhereItStood() {
        assertEquals(0, to(fold = 900..1000, rows = 1020, edge = 0))
        assertEquals(120, to(fold = 900..1000, rows = 1200, from = 120, edge = 0))
    }

    // Another fold over it was opened in between: the tapped row still shows.
    @Test
    fun closedItNeverLosesTheRowTapped() {
        assertEquals(600, to(fold = 1500..1600, rows = 1900, from = 100, edge = 0))
    }
}
