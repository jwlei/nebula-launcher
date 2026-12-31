package com.jwlei.nebula.ui

import com.jwlei.nebula.ui.FolderWidgetScroll.Place
import org.junit.Assert.assertEquals
import org.junit.Test

// Where a Folder widget's icons are after it is laid out again. How it moves
// is on a device (the androidTest of the same name).
class FolderWidgetScrollTest {

    @Test
    fun `scrolled sideways it stays between two pages`() {
        val place = Place.on(page = 1.6f, perPage = 4)
        assertEquals(4, place.icon)
        assertEquals(1.6f, place.page(perPage = 4, paged = false), CLOSE)
    }

    @Test
    fun `turning pages it starts on a whole one`() {
        assertEquals(1f, Place.on(page = 1.6f, perPage = 4).page(perPage = 4, paged = true), CLOSE)
        assertEquals(2f, Place.on(page = 2f, perPage = 4).page(perPage = 4, paged = true), CLOSE)
    }

    @Test
    fun `with more icons to a page it stays by the icon it was on`() {
        assertEquals(1f, Place.on(page = 2f, perPage = 4).page(perPage = 8, paged = true), CLOSE)
        assertEquals(1f, Place(icon = 5).page(perPage = 4, paged = false), CLOSE)
    }

    // Measured twice before it is laid out, it is asked where it is while
    // that is still to come.
    @Test
    fun `a page not laid out yet is the one it starts from`() {
        val pages = PagedGridLayoutManager(columns = 2, rows = 1).apply { startPage = 1.6f }
        assertEquals(1.6f, pages.page, CLOSE)
    }

    private companion object {
        const val CLOSE = 0.001f
    }
}
