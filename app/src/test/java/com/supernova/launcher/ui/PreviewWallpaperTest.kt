package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewWallpaperTest {

    @Test
    fun theBlurIsTheSameOnEveryScreenDensity() {
        assertEquals(5, PreviewWallpaper.softRadius(3f))
        assertEquals(1, PreviewWallpaper.softRadius(0.5f))
    }
}
