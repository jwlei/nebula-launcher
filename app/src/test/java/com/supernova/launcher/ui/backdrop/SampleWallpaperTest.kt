package com.supernova.launcher.ui.backdrop

import kotlin.test.Test
import kotlin.test.assertEquals

class SampleWallpaperTest {

    @Test
    fun `a picture wider than the screen loses its sides, evenly`() {
        // 1000x1000 onto a 1:2 screen: the middle 500 columns, all rows.
        assertEquals(SampleWallpaper.Crop(250, 0, 750, 1000), SampleWallpaper.crop(1000, 1000, 270, 540))
    }

    @Test
    fun `a picture taller than the screen loses its top and foot, evenly`() {
        // 736x1600 onto a 1:1 square: the middle 736 rows.
        assertEquals(SampleWallpaper.Crop(0, 432, 736, 1168), SampleWallpaper.crop(736, 1600, 300, 300))
    }
}
