package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Which page an app held at a side of the paged drawer brings in (#33).
class DrawerDragPagesTest {

    @Test
    fun onlyAFingerAtASideTurnsThePage() {
        assertEquals(-1, DrawerDragPages.side(x = 10f, width = 1000, edge = 60))
        assertEquals(0, DrawerDragPages.side(x = 61f, width = 1000, edge = 60))
        assertEquals(0, DrawerDragPages.side(x = 500f, width = 1000, edge = 60))
        assertEquals(1, DrawerDragPages.side(x = 940f, width = 1000, edge = 60))
    }

    @Test
    fun rightToLeftTheNextPageIsOnTheLeft() {
        assertEquals(1, DrawerDragPages.step(side = 1, rtl = false))
        assertEquals(1, DrawerDragPages.step(side = -1, rtl = true))
        assertEquals(0, DrawerDragPages.step(side = 0, rtl = true))
    }

    @Test
    fun itStopsAtTheFirstPageAndTheLast() {
        assertTrue(DrawerDragPages.turns(position = 0, pages = 3, step = 1))
        assertTrue(DrawerDragPages.turns(position = 2, pages = 3, step = -1))
        assertFalse(DrawerDragPages.turns(position = 0, pages = 3, step = -1))
        assertFalse(DrawerDragPages.turns(position = 2, pages = 3, step = 1))
        assertFalse(DrawerDragPages.turns(position = 0, pages = 1, step = 1))
        assertFalse(DrawerDragPages.turns(position = 1, pages = 3, step = 0))
    }

    // Loop drawer pages repeats the pages: 300 is the first of three, 302 the last.
    @Test
    fun loopedPagesDontWrapUnderADrag() {
        assertTrue(DrawerDragPages.turns(position = 300, pages = 3, step = 1))
        assertFalse(DrawerDragPages.turns(position = 300, pages = 3, step = -1))
        assertFalse(DrawerDragPages.turns(position = 302, pages = 3, step = 1))
    }
}
