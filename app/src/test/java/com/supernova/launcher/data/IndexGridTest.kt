package com.supernova.launcher.data

import com.supernova.launcher.data.IndexGrid.Shape
import org.junit.Assert.assertEquals
import org.junit.Test

class IndexGridTest {

    @Test
    fun `both on Auto keeps five columns and as many rows as the letters need`() {
        assertEquals(Shape(5, 6), IndexGrid.shape(letters = 26, columns = 0, rows = 0))
        assertEquals(Shape(5, 2), IndexGrid.shape(letters = 7, columns = 0, rows = 0))
    }

    @Test
    fun `set rows with Auto columns spread the letters over exactly those rows`() {
        assertEquals(Shape(7, 4), IndexGrid.shape(letters = 26, columns = 0, rows = 4))
        assertEquals(Shape(6, 4), IndexGrid.shape(letters = 21, columns = 0, rows = 4))
    }

    @Test
    fun `set rows hold their height when few letters leave some empty`() {
        // Five letters over four rows: two columns, three rows filled, one kept.
        assertEquals(Shape(2, 4), IndexGrid.shape(letters = 5, columns = 0, rows = 4))
        assertEquals(Shape(6, 5), IndexGrid.shape(letters = 12, columns = 6, rows = 5))
    }

    @Test
    fun `letters past the set rows add rows rather than drop letters`() {
        assertEquals(Shape(4, 7), IndexGrid.shape(letters = 26, columns = 4, rows = 3))
    }

    @Test
    fun `the rows' height has a gap between them, not after`() {
        assertEquals(60 * 5 + 16 * 4, IndexGrid.height(rows = 5, side = 60, gap = 16))
        assertEquals(0, IndexGrid.height(rows = 0, side = 60, gap = 16))
    }

    @Test
    fun `no letters still gives a grid`() {
        assertEquals(Shape(1, 3), IndexGrid.shape(letters = 0, columns = 0, rows = 3))
        assertEquals(Shape(5, 0), IndexGrid.shape(letters = 0, columns = 0, rows = 0))
    }
}
