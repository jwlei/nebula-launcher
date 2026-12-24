package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// The rows of an open folder that turns pages, counted again as its apps come
// and go, and the height they have to stand in.
class FolderPagedRowsTest {

    private fun rows(count: Int, most: Int = 4, mostOverDots: Int = most) =
        FolderPopup.pagedRows(count, columns = 3, most = most, mostOverDots = mostOverDots)

    @Test
    fun `an app taken out of a row of its own takes the row with it`() {
        assertEquals(2, rows(4))
        assertEquals(1, rows(3))
        assertEquals(2, rows(4))
    }

    @Test
    fun `no more rows than there is room for, the rest on further pages`() {
        assertEquals(4, rows(12))
        assertEquals(4, rows(13))
        assertEquals(2, rows(30, most = 2))
    }

    // The dots stand under the apps only when there is a page to turn to.
    @Test
    fun `the page dots take their room from a folder of several pages alone`() {
        assertEquals(4, rows(12, mostOverDots = 3))
        assertEquals(3, rows(13, mostOverDots = 3))
        assertEquals(1, FolderPopup.pagesOf(12, perPage = 12))
        assertEquals(2, FolderPopup.pagesOf(13, perPage = 9))
        assertEquals(0, FolderPopup.pagesOf(0, perPage = 9))
    }

    // A Pixel 9's screen, whose rows are 202 px and whose dots 42.
    private fun rowsIn(count: Int, share: Int, room: Int, estimate: Int? = null, upright: Boolean = false): Int {
        fun most(strip: Int) = FolderPopup.gridHeight(share, room - strip, estimate?.minus(strip), upright) / 202
        return FolderPopup.pagedRows(count, columns = 6, most = most(0), mostOverDots = most(42))
    }

    @Test
    fun `a card that fills the screen on its side has no more rows than stand under a large name`() {
        assertEquals(2, rowsIn(18, share = 777, room = 580))
        assertEquals(2, rowsIn(53, share = 777, room = 580))
        assertEquals("a small name leaves room for three", 3, rowsIn(53, share = 777, room = 713))
    }

    @Test
    fun `over the dock the guess holds upright alone`() {
        assertEquals(7, rowsIn(53, share = 1745, room = 1676, estimate = 1649, upright = true))
        assertEquals(2, rowsIn(53, share = 648, room = 460, estimate = 354))
    }

    @Test
    fun `never more than the room, whatever the guess says`() {
        assertEquals(400, FolderPopup.gridHeight(share = 700, room = 400, estimate = 500, upright = true))
        assertEquals(400, FolderPopup.gridHeight(share = 700, room = 400, estimate = null, upright = true))
        assertEquals(700, FolderPopup.gridHeight(share = 700, room = 900, estimate = 500, upright = false))
    }

    @Test
    fun `never less than one row, with no room for a whole one too`() {
        assertEquals(1, rows(0))
        assertEquals(1, rows(9, most = 0))
    }
}
