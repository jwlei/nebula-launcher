package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// A phone at 1 px a dp: 400 by 860, with the bars and the button off its room.
class PreviewGridMathTest {

    private val limits = PreviewGridLimits(controls = 38, gap = 12, leastCell = 96, leastSide = 56)
    private val upright = PreviewScreen(400, 860, ScreenCorners.NONE)
    private val turned = PreviewScreen(860, 400, ScreenCorners.NONE)

    private fun upright(tiles: Int) = PreviewGridMath(384, 740, upright, limits).fit(tiles)
    private fun turned(tiles: Int) = PreviewGridMath(844, 310, turned, limits).fit(tiles)

    private fun height(fit: PreviewGridFit, tiles: Int, screen: PreviewScreen): Int {
        val rows = (tiles + fit.columns - 1) / fit.columns
        return rows * (fit.pictureWidth * screen.height / screen.width + limits.controls + limits.gap)
    }

    @Test
    fun columnsFollowTheNumberOfPages() {
        assertEquals(listOf(1, 2, 2, 3, 4), listOf(1, 2, 3, 6, 10).map { upright(it).columns })
        assertEquals(listOf(1, 2, 3, 3, 5), listOf(1, 2, 3, 6, 10).map { turned(it).columns })
    }

    @Test
    fun allPagesAreInSightWhileTheyFit() {
        for (tiles in 1..12) {
            assertTrue("$tiles", height(upright(tiles), tiles, upright) <= 740)
            assertTrue("$tiles turned", height(turned(tiles), tiles, turned) <= 310)
        }
    }

    // Any other number of columns would show them smaller.
    @Test
    fun thePicturesAreAsLargeAsFits() {
        // Two columns of 192 less the gap would do for the width, but two
        // rows leave 740 / 2 - 50 = 320 for a picture's height.
        assertEquals(320 * 400 / 860, upright(3).pictureWidth)
        assertEquals(384 / 3 - 12, upright(6).pictureWidth)
        // A page alone stops at half the screen.
        assertEquals(200, upright(1).pictureWidth)
    }

    @Test
    fun aGridThatDoesNotFitKeepsTheSmallestSizeAndScrolls() {
        val many = upright(21)
        assertEquals(56, many.pictureWidth)
        assertTrue(height(many, 21, upright) > 740)
        assertEquals(56 * 860 / 400, turned(40).pictureWidth)
    }

    @Test
    fun aTurnedScreenHasMoreColumnsThanRows() {
        for (tiles in 2..15) {
            val columns = turned(tiles).columns
            assertTrue("$tiles in $columns", columns > (tiles + columns - 1) / columns)
        }
        // Nearly square, as an unfolded phone: still.
        val unfolded = PreviewGridMath(860, 700, PreviewScreen(880, 840, ScreenCorners.NONE), limits)
        assertEquals(3, unfolded.fit(4).columns)
    }

    @Test
    fun theControlsAlwaysHaveTheirRoom() {
        for (tiles in 1..101) {
            for ((fit, room) in listOf(upright(tiles) to 384, turned(tiles) to 844)) {
                assertTrue("$tiles", fit.cellWidth >= limits.leastCell)
                assertTrue("$tiles", fit.cellWidth >= fit.pictureWidth + limits.gap)
                assertTrue("$tiles", fit.cellWidth * fit.columns <= room)
            }
        }
    }
}
