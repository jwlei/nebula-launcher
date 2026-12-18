package com.supernova.launcher.ui.settings.preview

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlateLabelsTest {

    private val white = 0xFFFFFFFF.toInt()
    private val paleSheet = 0xFFF2F0F4.toInt()
    private val graphiteSheet = 0xFF1E1F22.toInt()
    private val yellow = 0xFFFFD54F.toInt()

    @Test
    fun aColourSheetBeforeAndroid11HasNoWallpaperUnderItsLabels() {
        assertFalse(PlateLabels.wallpaperShown(framed = true, sdk = 28))
        assertTrue(PlateLabels.wallpaperShown(framed = true, sdk = 30))
        // The Settings page shows the real wallpaper through its window.
        assertTrue(PlateLabels.wallpaperShown(framed = false, sdk = 28))
    }

    @Test
    fun aWhiteLabelOnAPaleSheetTurnsDark() {
        assertEquals(0xFF11161D.toInt(), PlateLabels.on(paleSheet, white))
    }

    @Test
    fun aWhiteLabelOnADarkSheetStaysWhite() {
        assertEquals(white, PlateLabels.on(graphiteSheet, white))
    }

    @Test
    fun aPickedLabelColourThatReadsOnThePlateIsKept() {
        assertEquals(yellow, PlateLabels.on(graphiteSheet, yellow))
    }
}
