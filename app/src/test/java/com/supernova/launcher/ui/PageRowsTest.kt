package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// How the Horizontal pages are cut with the favorites row on the first.
class PageRowsTest {

    private val apps = (1..50).toList()

    @Test
    fun `without the row every page holds the same`() {
        assertEquals(PageRows(6, 6), PageRows.of(rows = 6, pagePx = 1800, favoritesPx = 0))
        assertEquals(apps.chunked(24), PageRows(6, 6).cut(apps, columns = 4))
    }

    // Six rows of 300 px each.
    @Test
    fun `the row takes the place of the first page's rows it stands on`() {
        assertEquals(PageRows(5, 6), PageRows.of(rows = 6, pagePx = 1800, favoritesPx = 300))
        assertEquals("a little more is no row less", 5, PageRows.of(6, 1800, 340).first)
        assertEquals("much more is", 4, PageRows.of(6, 1800, 420).first)
        assertEquals("two rows of them", 4, PageRows.of(6, 1800, 560).first)
    }

    @Test
    fun `the first page keeps a row, and never has more than the others`() {
        assertEquals(1, PageRows.of(rows = 2, pagePx = 400, favoritesPx = 350).first)
        assertEquals(6, PageRows.of(rows = 6, pagePx = 1800, favoritesPx = 10).first)
    }

    @Test
    fun `no app is lost or shown twice between the pages`() {
        val pages = PageRows(first = 2, rest = 3).cut(apps, columns = 4)
        assertEquals(listOf(8, 12, 12, 12, 6), pages.map { it.size })
        assertEquals(apps, pages.flatten())
        assertEquals(listOf(listOf(1, 2)), PageRows(2, 3).cut(listOf(1, 2), columns = 4))
        assertEquals(emptyList<List<Int>>(), PageRows(2, 3).cut(emptyList<Int>(), columns = 4))
    }

    // A tile 280 px tall, 250 with its name on one line.
    @Test
    fun `a page's rows share its height, the first page's what the row leaves`() {
        val measured = intArrayOf(280, 250)
        val tiles = PageTileSizes.of(measured, PageRows(first = 4, rest = 6), pagePx = 1800, favoritesPx = 600)
        assertEquals(PageTileSizes(firstPx = 300, restPx = 300, contentPx = 280, compactPx = 250), tiles)
        assertEquals(PageTileSizes(), PageTileSizes.of(null, PageRows(6, 6), pagePx = 1800, favoritesPx = 0))
    }
}
