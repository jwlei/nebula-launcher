package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// Nebula: labels straight on a wallpaper that supports dark text are dark,
// with a light shadow if any.
class WallpaperLabelsTest {

    private val light = 0xFFFFFFFF.toInt()
    private val clear = 0x00000000

    @Test
    fun aWallpaperThatSupportsDarkTextGetsDarkLabels() {
        assertTrue(WallpaperLabels.dark(wallpaperDarkText = true, homeTint = clear))
        assertEquals(WallpaperLabels.DARK, WallpaperLabels.color(light, dark = true))
    }

    @Test
    fun aDarkWallpaperOrOneWithNoColoursKeepsLightLabels() {
        assertFalse(WallpaperLabels.dark(wallpaperDarkText = false, homeTint = clear))
        assertFalse(WallpaperLabels.dark(wallpaperDarkText = null, homeTint = clear))
        assertEquals(light, WallpaperLabels.color(light, dark = false))
    }

    // A dense home screen tint is what the labels stand on then.
    @Test
    fun underADenseHomeTintTheLabelsStayLight() {
        assertFalse(WallpaperLabels.dark(wallpaperDarkText = true, homeTint = 0x99000000.toInt()))
        assertTrue(WallpaperLabels.dark(wallpaperDarkText = true, homeTint = 0x20000000))
    }

    // The Theme preview's Panels label: on a see-through panel it stands on
    // the wallpaper, so a pale one makes it dark.
    @Test
    fun aSeeThroughPanelsLabelIsDarkOnAPaleWallpaper() {
        val clearGlass = 0x24FFFFFF
        assertEquals(WallpaperLabels.DARK, WallpaperLabels.onPanel(light, false, true, clearGlass))
        assertEquals(light, WallpaperLabels.onPanel(light, false, false, clearGlass))
    }

    @Test
    fun aPanelsLabelOnASolidPanelOrWithItsOwnTextColourKeepsIt() {
        assertEquals(light, WallpaperLabels.onPanel(light, false, true, 0xE60C0E16.toInt()))
        assertEquals(light, WallpaperLabels.onPanel(light, true, true, 0x24FFFFFF))
    }

    @Test
    fun darkLabelsGetALightShadowNotTheDarkOne() {
        assertEquals(WallpaperLabels.DARK_SHADOW, LabelShadow.shadowColor(darkOnWallpaper = true))
        assertNotEquals(WallpaperLabels.DARK_SHADOW, LabelShadow.shadowColor(darkOnWallpaper = false))
    }

    // The automatic shadow is for light text on a light wallpaper: dark
    // labels there get none unless it is turned on.
    @Test
    fun darkLabelsOnALightWallpaperGetNoAutomaticShadow() {
        assertFalse(LabelShadow.shows(null, pref = false, onWallpaper = true, lightText = false) { true })
    }
}
