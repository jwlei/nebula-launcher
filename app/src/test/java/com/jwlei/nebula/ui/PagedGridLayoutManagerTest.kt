package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// Which page an open folder is on once it has more or fewer rows, as apps
// are put back or taken out while it is open.
class PagedGridLayoutManagerTest {

    private fun pageAfter(from: Float, rows: Int, now: Int, vertical: Boolean = true): Float =
        PagedGridLayoutManager(COLUMNS, rows, vertical).apply {
            startPage = from
            this.rows = now
        }.page

    @Test
    fun `up and down it stays on the page with its first app in view`() {
        assertEquals(0f, pageAfter(from = 1f, rows = 1, now = 2))
        assertEquals(1f, pageAfter(from = 2f, rows = 1, now = 2))
        assertEquals(2f, pageAfter(from = 1f, rows = 2, now = 1))
    }

    @Test
    fun `caught between two pages it goes to the nearest`() {
        assertEquals(1f, pageAfter(from = 1.8f, rows = 1, now = 2))
    }

    // Its pages are as wide as they were.
    @Test
    fun `sideways it stays on its page`() {
        assertEquals(1f, pageAfter(from = 1f, rows = 1, now = 2, vertical = false))
        assertEquals(1.4f, pageAfter(from = 1.4f, rows = 2, now = 1, vertical = false))
    }

    private companion object {
        const val COLUMNS = 4
    }
}
