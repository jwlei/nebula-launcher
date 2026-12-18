package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemBarIconsTest {
    @Test
    fun navButtonsCanFollowTheStatusBarChoice() {
        val prefs = LauncherPrefs(
            darkStatusIcons = StatusBarIcons.WALLPAPER,
            navBarButtons = NavBarButtons.STATUS_BAR
        )
        assertEquals(StatusBarIcons.WALLPAPER, SystemBarIcons.navChoice(prefs))
        assertEquals(StatusBarIcons.DARK, SystemBarIcons.navChoice(prefs.copy(navBarButtons = NavBarButtons.DARK)))
    }

    // Nebula: until another choice is made, both bars follow what is under
    // them, not light or dark mode.
    @Test
    fun barsDefaultToWhatIsUnderThem() {
        assertEquals(StatusBarIcons.WALLPAPER, LauncherPrefs().darkStatusIcons)
        assertEquals(NavBarButtons.WALLPAPER, LauncherPrefs().navBarButtons)
        assertEquals(NavBarButtons.AUTO, NavBarButtons.fromName("SOMETHING_ELSE"))
    }

    // Light mode, a dark wallpaper, nothing changed: light icons, where the
    // theme's dark ones were black on black (Android 9 seen).
    @Test
    fun inLightModeTheDefaultReadsADarkWallpaper() {
        val prefs = LauncherPrefs()
        assertFalse(SystemBarIcons.lightBar(prefs.darkStatusIcons, false, prefs.transparentStatus) { false })
        assertFalse(SystemBarIcons.lightBar(SystemBarIcons.navChoice(prefs), false, prefs.transparentNav) { false })
        // And a pale one still gets dark icons.
        assertTrue(SystemBarIcons.lightBar(prefs.darkStatusIcons, false, prefs.transparentStatus) { true })
    }

    // Light mode on a pale wallpaper, a black drawer or search window over
    // it (Black and graphite): light icons over the panel.
    @Test
    fun theDefaultReadsADarkPanelOverAPaleWallpaper() {
        val prefs = LauncherPrefs()
        assertFalse(SystemBarIcons.lightBar(prefs.darkStatusIcons, false, true, surfaceDarkIcons = false) { true })
    }

    @Test
    fun wallpaperChoiceNeedsATransparentBar() {
        assertTrue(SystemBarIcons.lightBar(StatusBarIcons.WALLPAPER, night = true, transparent = true) { true })
        assertFalse(SystemBarIcons.lightBar(StatusBarIcons.WALLPAPER, night = false, transparent = false) { true })
        assertFalse(SystemBarIcons.lightBar(StatusBarIcons.AUTO, night = true, transparent = true) { true })
    }

    @Test
    fun anOpenDrawerDecidesForTheWallpaperChoice() {
        // A light drawer over a dark wallpaper: dark icons (#502).
        assertTrue(SystemBarIcons.lightBar(StatusBarIcons.WALLPAPER, false, true, surfaceDarkIcons = true) { false })
        assertFalse(SystemBarIcons.lightBar(StatusBarIcons.WALLPAPER, false, true, surfaceDarkIcons = false) { true })
        // One the wallpaper shows through leaves it to the wallpaper.
        assertNull(SystemBarIcons.surfaceDarkIcons(0x40FFFFFF))
        assertNull(SystemBarIcons.surfaceDarkIcons(null))
        // The other choices don't look under the bar.
        assertTrue(SystemBarIcons.lightBar(StatusBarIcons.AUTO, false, true, surfaceDarkIcons = false) { false })
        assertFalse(SystemBarIcons.lightBar(StatusBarIcons.DARK, false, true, surfaceDarkIcons = true) { true })
    }
}
