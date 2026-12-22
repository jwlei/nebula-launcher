package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A phone at 1 px a dp: 400 by 860, with the bars, the title and the bar at
// the foot off its room.
class PreviewGridMathTest {

    private val limits = PreviewGridLimits(controls = 52, gap = 12, leastCell = 108, leastSide = 96)
    private val upright = PreviewScreen(400, 860, ScreenCorners.NONE)
    private val turned = PreviewScreen(860, 400, ScreenCorners.NONE)

    private fun upright(pages: Int) = PreviewGridMath(380, 660, upright, limits).fit(pages)
    private fun turned(pages: Int) = PreviewGridMath(840, 220, turned, limits).fit(pages)

    private fun height(fit: PreviewGridFit, pages: Int, screen: PreviewScreen): Int {
        val rows = (pages + fit.columns - 1) / fit.columns
        return rows * (fit.pictureWidth * screen.height / screen.width + limits.controls)
    }

    @Test
    fun columnsFollowTheNumberOfPages() {
        assertEquals(listOf(1, 2, 2, 2, 3, 3, 3), (1..7).map { upright(it).columns })
        assertEquals(listOf(1, 2, 3, 3), (1..4).map { turned(it).columns })
    }

    @Test
    fun allPagesAreInSightWhileTheyFit() {
        for (pages in 1..30) {
            assertEquals("$pages", upright(pages).fits, height(upright(pages), pages, upright) <= 660)
            assertEquals("$pages turned", turned(pages).fits, height(turned(pages), pages, turned) <= 220)
        }
        assertTrue(upright(6).fits)
        assertTrue(turned(3).fits)
    }

    // Any other number of columns would show them smaller.
    @Test
    fun thePicturesAreAsLargeAsFits() {
        // Two columns of 190 less the gap would do for the width, but two
        // rows leave 660 / 2 - 52 = 278 for a picture's height.
        assertEquals(278 * 400 / 860, upright(3).pictureWidth)
        assertEquals(380 / 3 - 12, upright(6).pictureWidth)
        // A page alone stops at half the screen.
        assertEquals(200, upright(1).pictureWidth)
    }

    // As many side by side as stay large enough, as wide as they then can be.
    @Test
    fun aGridThatDoesNotFitFillsTheWidthAndScrolls() {
        val many = upright(21)
        assertFalse(many.fits)
        assertEquals(3, many.columns)
        assertEquals(380 / 3 - 12, many.pictureWidth)
        assertFalse(turned(4).fits)
        assertEquals(840 / 3 - 12, turned(4).pictureWidth)
    }

    @Test
    fun aTurnedScreenHasMoreColumnsThanRowsWhileTheyFit() {
        for (pages in 2..3) {
            val columns = turned(pages).columns
            assertTrue("$pages in $columns", columns > (pages + columns - 1) / columns)
        }
        // Nearly square, as an unfolded phone: still.
        val unfolded = PreviewGridMath(860, 700, PreviewScreen(880, 840, ScreenCorners.NONE), limits)
        assertEquals(3, unfolded.fit(4).columns)
    }

    @Test
    fun theControlsAlwaysHaveTheirRoom() {
        for (pages in 1..100) {
            for ((fit, room) in listOf(upright(pages) to 380, turned(pages) to 840)) {
                assertTrue("$pages", fit.cellWidth >= limits.leastCell)
                assertTrue("$pages", fit.cellWidth >= fit.pictureWidth + limits.gap)
                assertTrue("$pages", fit.cellWidth * fit.columns <= room)
            }
        }
    }

    @Test
    fun theRowsPictureIsMostOfTheScreenOrAsHighAsTheRoom() {
        assertEquals(236, PreviewGridMath.rowPicture(upright, 660, limits))
        assertEquals((220 - 52) * 860 / 400, PreviewGridMath.rowPicture(turned, 220, limits))
        // Hardly any room: its controls still fit under it.
        assertEquals(96, PreviewGridMath.rowPicture(upright, 60, limits))
    }

    @Test
    fun manyPagesAreTakenSmallerThanTheyShow() {
        assertEquals(236, PreviewPictures.width(236, pages = 5, upright))
        val each = PreviewPictures.width(900, pages = 100, upright)
        assertTrue(each * (each * 860L / 400) * 100 <= 8_000_000)
        assertTrue(each > 150)
    }
}
