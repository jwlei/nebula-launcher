package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// The rows of an open folder that turns pages, counted again as its apps come
// and go.
class FolderPagedRowsTest {

    private fun rows(count: Int, most: Int = 4) = FolderPopup.pagedRows(count, columns = 3, most = most)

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

    @Test
    fun `never less than one row, with no room for a whole one too`() {
        assertEquals(1, rows(0))
        assertEquals(1, rows(9, most = 0))
    }
}
