package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// The rows of an open folder that turns pages, counted again as its apps come
// and go.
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

    @Test
    fun `never less than one row, with no room for a whole one too`() {
        assertEquals(1, rows(0))
        assertEquals(1, rows(9, most = 0))
    }
}
