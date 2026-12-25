package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RowCascadeTest {

    @Test
    fun `the first row starts 60 ms in and takes 140, each next one 25 ms later`() {
        assertEquals(0f, RowTiming.part(60f, 0), 0f)
        assertEquals(0.5f, RowTiming.part(130f, 0), 0.001f)
        assertEquals(1f, RowTiming.part(200f, 0), 0.001f)
        assertEquals(0f, RowTiming.part(135f, 3), 0f)
        assertEquals(0.5f, RowTiming.part(205f, 3), 0.001f)
    }

    @Test
    fun `rows past the ninth come with it, and all are up at the end`() {
        assertEquals(RowTiming.part(300f, 8), RowTiming.part(300f, 13), 0f)
        for (row in 0..20) assertEquals(1f, RowTiming.part(RowTiming.TOTAL_MS, row), 0f)
    }

    @Test
    fun `under a finger the rows come by how far the sheet is up`() {
        assertEquals(0f, RowTiming.underPull(0f), 0f)
        assertEquals(0f, RowTiming.underPull(DrawerOpenCurve.CONTENT_FADE_START), 0f)
        assertEquals(RowTiming.TOTAL_MS, RowTiming.underPull(1f), 0.001f)
        val steps = (0..20).map { RowTiming.underPull(it / 20f) }
        assertEquals(steps.sorted(), steps)
        // The last row is still on its way with the sheet nearly up.
        assertTrue(RowTiming.part(RowTiming.underPull(0.95f), 8) < 1f)
    }
}
