package com.supernova.launcher.ui

import android.app.WallpaperColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    fun aDarkThemeHintDecides() {
        // On pale colours, by day: light text.
        assertFalse(WallpaperStatusIcons.darkText(hints = 2, main = listOf(PALE), picture = PALE, night = false))
    }

    // The system can ask for dark text on a dark wallpaper (#741).
    @Test
    fun aDarkTextHintLosesToAWallpaperThatReadsDark() {
        assertFalse(WallpaperStatusIcons.darkText(hints = 1, main = listOf(PALE), picture = DARK, night = false))
        assertFalse(WallpaperStatusIcons.darkText(hints = 1, main = listOf(DARK), picture = null, night = false))
    }

    @Test
    fun aDarkSubjectOnAPaleWallpaperKeepsTheDarkTextHint() {
        // The subject is the most striking colour, so the system lists it first.
        assertTrue(WallpaperStatusIcons.darkText(hints = 1, main = listOf(DARK), picture = PALE, night = true))
        assertTrue(WallpaperStatusIcons.darkText(hints = 1, main = listOf(DARK, PALE), picture = null, night = true))
    }

    @Test
    fun aDarkTextHintWithNothingToReadIsTrusted() {
        assertTrue(WallpaperStatusIcons.darkText(hints = 1, main = emptyList(), picture = null, night = true))
    }

    // Else it inherits the previous wallpaper's dark-text hint (#741).
    @Test
    fun aWallpaperWithoutColoursClearsTheAnnouncedOnes() {
        try {
            WallpaperStatusIcons.announce(someColors())
            assertNotNull(WallpaperStatusIcons.announced)
            WallpaperStatusIcons.announce(null)
            assertNull(WallpaperStatusIcons.announced)
        } finally {
            WallpaperStatusIcons.announce(null)
        }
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

    // Made without its constructor, which the test's android.jar has no code for.
    private fun someColors(): WallpaperColors {
        val type = Class.forName("sun.misc.Unsafe")
        val unsafe = type.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val made = type.getMethod("allocateInstance", Class::class.java).invoke(unsafe, WallpaperColors::class.java)
        return made as WallpaperColors
    }

    private companion object {
        const val PALE = 0xFFF6DCC8.toInt()
        const val DARK = 0xFF2A1F4A.toInt()
    }
}
