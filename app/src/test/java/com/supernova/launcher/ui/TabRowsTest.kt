package com.supernova.launcher.ui

import com.supernova.launcher.ui.TabRows.Spot
import kotlin.test.Test
import kotlin.test.assertEquals

// The drawer's tabs in several rows: a bar 300 wide, rows 48 tall.
class TabRowsTest {

    private fun bar(centered: Boolean = false, rtl: Boolean = false) = TabRows(300, 48, centered, rtl)
    private val widths = listOf(100, 120, 90, 60)

    @Test
    fun `a tab that has no room starts the next row`() {
        assertEquals(listOf(0..1, 2..3), bar().rows(widths))
        assertEquals(listOf(Spot(0, 0), Spot(100, 0), Spot(0, 48), Spot(90, 48)), bar().place(widths))
    }

    @Test
    fun `tabs that just fit stay in one row`() {
        assertEquals(listOf(0..2), bar().rows(listOf(100, 100, 100)))
    }

    @Test
    fun `a tab wider than the bar has a row to itself`() {
        assertEquals(listOf(0..0, 1..1, 2..2), bar().rows(listOf(50, 400, 50)))
        assertEquals(emptyList(), bar().rows(emptyList()))
    }

    @Test
    fun `centred, each row is in the middle by itself`() {
        assertEquals(listOf(Spot(40, 0), Spot(140, 0), Spot(75, 48), Spot(165, 48)), bar(centered = true).place(widths))
    }

    @Test
    fun `right to left a row starts at the right`() {
        assertEquals(listOf(Spot(200, 0), Spot(80, 0), Spot(210, 48), Spot(150, 48)), bar(rtl = true).place(widths))
    }

    @Test
    fun `a held tab takes the place it is nearest, rows below it too`() {
        val slots = listOf(0, 1, 2, 3)
        assertEquals(0, bar().moveTo(widths, slots, from = 0, middleX = 50f, middleY = 24f).slot)
        // Down to the end of the second row.
        val move = bar().moveTo(widths, slots, from = 0, middleX = 230f, middleY = 72f)
        assertEquals(3, move.slot)
        // The others as they will be: 120, 90 and 60 fill the first row.
        assertEquals(listOf(Spot(0, 48), Spot(0, 0), Spot(120, 0), Spot(210, 0)), move.spots)
    }

    @Test
    fun `a tab that can't be moved keeps its place in the order`() {
        // The last one is Work: the held tab goes no further than before it.
        val move = bar().moveTo(widths, listOf(0, 1, 2), from = 0, middleX = 290f, middleY = 90f)
        assertEquals(2, move.slot)
        assertEquals(Spot(100, 48), move.spots[3])
    }
}
