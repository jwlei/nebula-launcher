package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `one row unless told otherwise`() {
        assertEquals(1, TopRows.of(LauncherPrefs()))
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
        val room = TopRowsRoom().apply { onLaidOut() }
        assertEquals(700, room.of(700, widthPx = 400, keyboardUp = false))
        assertEquals(700, room.of(400, widthPx = 400, keyboardUp = true))
        assertEquals(650, room.of(650, widthPx = 400, keyboardUp = false))
    }

    @Test
    fun `turned with the keyboard up, the other orientation's room is not kept`() {
        val room = TopRowsRoom().apply { onLaidOut() }
        room.of(700, widthPx = 400, keyboardUp = false)
        assertEquals(120, room.of(120, widthPx = 900, keyboardUp = true))
        assertEquals(300, room.of(300, widthPx = 900, keyboardUp = false))
    }

    // How many top rows a drawer shows that has that height for them and the
    // pages: rows of 240 px over a list whose own are 294, as on a phone of
    // 1080 x 2340.
    private fun shownIn(sharedPx: Int, set: Int, stripPx: Int = 0): Int =
        TopRows.fitting(List(set) { 240 }, TopRows.allowance(sharedPx, stripPx, listRowPx = 294))

    @Test
    fun `lying down the pages keep room for two rows whatever is set`() {
        for (set in 3..5) {
            assertEquals("with a tab bar, $set rows", 1, shownIn(sharedPx = 480, set = set))
            assertEquals("no bars at all, $set rows", 1, shownIn(sharedPx = 900, set = set))
        }
    }

    @Test
    fun `upright the same rows all show, and leave two of the list's`() {
        for (set in 3..5) assertEquals(set, shownIn(sharedPx = 1800, set = set))
        assertEquals("the strip between them counts", 4, shownIn(sharedPx = 1800, set = 5, stripPx = 60))
    }

    @Test
    fun `a height not known, or none at all, leaves one row`() {
        assertEquals(1, shownIn(sharedPx = 0, set = 5))
        assertEquals(1, shownIn(sharedPx = -200, set = 5))
    }

    @Test
    fun `turned, the old window's height counts for nothing until the next layout`() {
        val room = TopRowsRoom()
        assertEquals("never laid out", 0, room.of(1800, widthPx = 1080, keyboardUp = false))
        room.onLaidOut()
        assertEquals(1800, room.of(1800, widthPx = 1080, keyboardUp = false))

        room.onResized()
        assertEquals(0, room.of(1800, widthPx = 1080, keyboardUp = false))
        assertEquals("nor the one kept for a keyboard", 0, room.of(1800, widthPx = 1080, keyboardUp = true))

        room.onLaidOut()
        assertEquals(480, room.of(480, widthPx = 2340, keyboardUp = false))
    }

    // At the bottom the row lies over the start of the list.
    @Test
    fun `a row at the bottom gives way before the app list has no room`() {
        fun leaves(sharedPx: Int) = TopRows.leavesList(sharedPx, rowPx = 300, listRowPx = 270)
        assertTrue("upright", leaves(1500))
        assertTrue("a row's icons are left", leaves(480))
        assertFalse("on its side with a dock", leaves(320))
        assertTrue("not laid out yet", leaves(0))
    }
}
