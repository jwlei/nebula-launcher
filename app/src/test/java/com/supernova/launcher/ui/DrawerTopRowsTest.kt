package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The drawer's Top row as one to five rows: how many the apps fill, how many
// the drawer has room for, and what the pages under them give up.
class DrawerTopRowsTest {

    private fun prefs(rows: Int) = LauncherPrefs(drawerExtras = DrawerExtras(drawerTopRows = rows).encode())

    // The sizes of the rows that many recent apps make.
    private fun rowsOf(recent: Int, columns: Int, set: Int): List<Int> =
        TopRows.cut((1..recent).take(TopRows.slots(prefs(set), columns)), columns).map { it.size }

    @Test
    fun `one row unless told otherwise, and one stores nothing`() {
        assertEquals(1, TopRows.of(LauncherPrefs()))
        assertEquals("", DrawerExtras(drawerTopRows = 1).encode())
        assertEquals(4, TopRows.of(prefs(4)))
    }

    @Test
    fun `a stored count out of range is held to one to five`() {
        assertEquals(1, TopRows.of(prefs(0)))
        assertEquals(TopRows.MAX, TopRows.of(prefs(9)))
    }

    @Test
    fun `the newest apps fill the first row, then the next`() {
        assertEquals(listOf(listOf(1, 2, 3), listOf(4, 5, 6)), TopRows.cut((1..6).toList(), columns = 3))
    }

    @Test
    fun `more apps than places fill the rows asked for and no more`() {
        assertEquals(listOf(5), rowsOf(recent = 40, columns = 5, set = 1))
        assertEquals(listOf(5, 5, 5), rowsOf(recent = 40, columns = 5, set = 3))
        assertEquals(List(5) { 12 }, rowsOf(recent = 100, columns = 12, set = 5))
    }

    @Test
    fun `fewer apps than places leave no empty row, and the last one short`() {
        assertEquals(listOf(5, 2), rowsOf(recent = 7, columns = 5, set = 5))
        assertEquals(listOf(5, 5), rowsOf(recent = 10, columns = 5, set = 5))
        assertEquals(listOf(3), rowsOf(recent = 3, columns = 5, set = 5))
        assertTrue(rowsOf(recent = 0, columns = 5, set = 5).isEmpty())
    }

    @Test
    fun `a short drawer shows the rows that fit, always the first`() {
        val five = List(5) { 80 }
        assertEquals(5, TopRows.fitting(five, 400))
        assertEquals(4, TopRows.fitting(five, 399))
        assertEquals(1, TopRows.fitting(five, 100))
        assertEquals(1, TopRows.fitting(five, 0))
        assertEquals(1, TopRows.fitting(five, -300))
    }

    @Test
    fun `a row of two-line labels counts as tall as it is`() {
        assertEquals(2, TopRows.fitting(listOf(80, 96, 80), 200))
        assertEquals(3, TopRows.fitting(listOf(80, 96, 80), 256))
    }

    // Six rows in 600 are 100 each; two hundred of it to the top rows leaves
    // four of those.
    @Test
    fun `top rows past the first take the place of a page's rows`() {
        assertEquals(6, TopRows.pageRows(set = 6, heightPx = 600, extraPx = 0))
        assertEquals(4, TopRows.pageRows(set = 6, heightPx = 400, extraPx = 200))
        assertEquals(2, TopRows.pageRows(set = 6, heightPx = 280, extraPx = 320))
        assertEquals(1, TopRows.pageRows(set = 2, heightPx = 200, extraPx = 320))
    }

    @Test
    fun `an open keyboard leaves the rows the room they had without it`() {
        val room = TopRowsRoom()
        assertEquals(700, room.of(700, widthPx = 400, keyboardUp = false))
        assertEquals(700, room.of(400, widthPx = 400, keyboardUp = true))
        assertEquals(650, room.of(650, widthPx = 400, keyboardUp = false))
    }

    @Test
    fun `turned with the keyboard up, the other orientation's room is not kept`() {
        val room = TopRowsRoom()
        room.of(700, widthPx = 400, keyboardUp = false)
        assertEquals(120, room.of(120, widthPx = 900, keyboardUp = true))
        assertEquals(300, room.of(300, widthPx = 900, keyboardUp = false))
    }
}
