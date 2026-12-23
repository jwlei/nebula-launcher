package com.supernova.launcher.ui

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

// A page's picture is the screen in small.
class PagePreviewShapeTest {

    private val corners = ScreenCorners(bottomLeft = 80, bottomRight = 60, topLeft = 120, topRight = 100)

    @Test
    fun sizeAndCornersShrinkTogether() {
        val picture = PreviewScreen(1080, 2400, corners).picture(270, plainCorner = 16f)
        assertEquals(PagePreviewShape(270, 600, listOf(30f, 25f, 15f, 20f)), picture)
        // Smaller, as in the grid: the same shape still.
        val small = PreviewScreen(1080, 2400, corners).picture(108, plainCorner = 16f)
        assertEquals(PagePreviewShape(108, 240, listOf(12f, 10f, 6f, 8f)), small)
    }

    @Test
    fun aTurnedScreenGivesAWidePicture() {
        assertEquals(270, PreviewScreen(2400, 1080, corners).picture(600, plainCorner = 16f).height)
    }

    // Split screen: only the corners the window reaches are reported.
    @Test
    fun aCornerNotReportedIsAPlainOne() {
        val top = ScreenCorners(bottomLeft = 0, bottomRight = 0, topLeft = 120, topRight = 120)
        assertEquals(listOf(30f, 30f, 16f, 16f), PreviewScreen(1080, 1200, top).picture(270, 16f).corners)
    }

    @Test
    fun radiiGoClockwiseInPairs() {
        val radii = PagePreviewShape(1, 1, listOf(1f, 2f, 3f, 4f)).radii()
        assertArrayEquals(floatArrayOf(1f, 1f, 2f, 2f, 3f, 3f, 4f, 4f), radii, 0f)
    }
}
