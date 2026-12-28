package com.supernova.launcher.ui

import com.supernova.launcher.ui.theme.ContrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GridInkTest {

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val blue = 0xFF2E89FF.toInt()
    private val amber = 0xFFFFB300.toInt()
    private val pale = 0xFFF2F2F2.toInt()

    @Test
    fun lightLabelsHaveLightMarksOnABlackCasing() {
        val ink = GridInk.of(white, amber)
        assertEquals(white, ink.mark)
        assertEquals(black, ink.casing)
        assertEquals("the accent as picked", amber, ink.accent)
    }

    @Test
    fun darkLabelsHaveDarkMarksOnAWhiteCasing() {
        val ink = GridInk.of(WallpaperLabels.DARK, blue)
        assertEquals(WallpaperLabels.DARK, ink.mark)
        assertEquals(white, ink.casing)
    }

    // A Label color the person set is what the labels wear: the marks go by it.
    @Test
    fun aPickedLabelColourCounts() {
        assertEquals(white, GridInk.of(0xFFFFF59D.toInt(), blue).mark)
        assertEquals(WallpaperLabels.DARK, GridInk.of(0xFF1A237E.toInt(), blue).mark)
    }

    @Test
    fun withDarkMarksEveryColourReadsOnAPaleWallpaper() {
        val ink = GridInk.of(WallpaperLabels.DARK, amber)
        for (color in listOf(ink.accent, ink.even, ink.refused)) {
            assertTrue(Integer.toHexString(color), ContrastRatio.of(color, pale) >= ContrastRatio.TEXT_MIN)
        }
    }

    @Test
    fun anAccentThatReadsThereStaysAsPicked() {
        val indigo = 0xFF5C6BC0.toInt()
        assertEquals(indigo, GridInk.of(WallpaperLabels.DARK, indigo).accent)
    }
}
