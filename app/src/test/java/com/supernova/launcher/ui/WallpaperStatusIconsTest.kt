package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperStatusIconsTest {
    @Test
    fun darkTextHintMeansDarkIcons() {
        assertTrue(WallpaperStatusIcons.darkIconsForHints(1))
        assertTrue(WallpaperStatusIcons.darkIconsForHints(1 or 4))
        // Dark theme hint alone, or no hints: light icons.
        assertFalse(WallpaperStatusIcons.darkIconsForHints(2))
        assertFalse(WallpaperStatusIcons.darkIconsForHints(0))
    }

    @Test
    fun theSystemsHintDecidesWhenItGivesOne() {
        // Dark text hint on dark colours, at night: still dark.
        assertTrue(WallpaperStatusIcons.darkText(hints = 1, main = listOf(DARK), picture = DARK, night = true))
        // Dark theme hint on pale colours, by day: light.
        assertFalse(WallpaperStatusIcons.darkText(hints = 2, main = listOf(PALE), picture = PALE, night = false))
    }

    @Test
    fun withNoHintNebulasOwnCopyOfThePictureDecides() {
        assertTrue(WallpaperStatusIcons.darkText(hints = 4, main = listOf(DARK), picture = PALE, night = true))
        assertFalse(WallpaperStatusIcons.darkText(hints = null, main = emptyList(), picture = DARK, night = false))
    }

    @Test
    fun withNoPictureTheMainColoursDecideByTheirMeanLightness() {
        // Android 17's pale peach wallpaper: hints 4 ("from a bitmap" alone),
        // the orange sun first, the pale peach after.
        val dawn = listOf(0xFFFF8B5C, 0xFFD08683, 0xFFFFDABF, 0xFFFDEDDA).map { it.toInt() }
        assertTrue(WallpaperStatusIcons.darkText(hints = 4, main = dawn, picture = null, night = true))
        val dusk = listOf(DARK, 0xFF404040.toInt())
        assertFalse(WallpaperStatusIcons.darkText(hints = 0, main = dusk, picture = null, night = false))
    }

    @Test
    fun withNothingKnownLightOrDarkModeDecides() {
        assertTrue(WallpaperStatusIcons.darkText(hints = null, main = emptyList(), picture = null, night = false))
        assertFalse(WallpaperStatusIcons.darkText(hints = 0, main = emptyList(), picture = null, night = true))
    }

    @Test
    fun aPicturesMeanColourAveragesItsPixels() {
        assertEquals(0xFF808080.toInt(), PictureColor.mean(IntArray(14) { 0xFF808080.toInt() }))
        val halves = IntArray(14) { if (it % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
        // Every 7th pixel: 0 (white) and 7 (black).
        assertEquals(0xFF7F7F7F.toInt(), PictureColor.mean(halves))
        assertEquals(0xFF000000.toInt(), PictureColor.mean(IntArray(0)))
    }

    @Test
    fun wallpaperChoiceReadsBackByName() {
        assertEquals(StatusBarIcons.WALLPAPER, StatusBarIcons.fromName("WALLPAPER"))
        assertEquals(StatusBarIcons.AUTO, StatusBarIcons.fromName("AUTO"))
        assertEquals(StatusBarIcons.WALLPAPER, StatusBarIcons.fromName("SOMETHING_ELSE"))
    }

    private companion object {
        const val PALE = 0xFFF6DCC8.toInt()
        const val DARK = 0xFF2A1F4A.toInt()
    }
}
