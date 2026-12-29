package com.jwlei.nebula.ui

import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.ScreenPrefs
import com.jwlei.nebula.data.withScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemBarIconsTest {
    @Test
    fun defaultStatusIconsFollowWallpaperChangesRegardlessOfTheme() {
        val prefs = LauncherPrefs()
        for (night in listOf(false, true)) {
            assertTrue(SystemBarIcons.lightStatusBar(prefs, night, null) { true })
            assertFalse(SystemBarIcons.lightStatusBar(prefs, night, null) { false })
        }
    }

    @Test
    fun automaticStatusIconsRespectBlackBandAndScrimBehindDrawer() {
        val prefs = LauncherPrefs(home = HomePrefs(showScrims = true))
        // The wallpaper is asked about as the top shade leaves it.
        assertFalse(SystemBarIcons.lightStatusBar(prefs, false, null) { shaded -> !shaded })
        assertTrue(SystemBarIcons.lightStatusBar(prefs, false, true) { false })
        assertFalse(
            SystemBarIcons.lightStatusBar(prefs.withScreen { copy(transparentStatus = false) }, false, true) { true }
        )
    }

    // Nebula: half black at the very top and 45% behind the icons, the shade
    // leaves a pale wallpaper light enough for dark icons (white at 0.26, where
    // black and white read alike at 0.179), and a mid-light one not.
    @Test
    fun aPaleWallpaperKeepsDarkIconsUnderTheTopShade() {
        val prefs = LauncherPrefs(home = HomePrefs(showScrims = true))
        fun darkIcons(argb: Long): Boolean {
            val read = WallpaperStatusIcons.reading(1, listOf(argb.toInt()), argb.toInt(), night = false)
            assertTrue(read.darkText)
            return SystemBarIcons.lightStatusBar(prefs, false, null) { if (it) read.underShade else read.darkText }
        }
        assertTrue(darkIcons(0xFFFFFFFF))
        assertTrue(darkIcons(0xFFF6DCC8))
        assertFalse(darkIcons(0xFFB0B0B0))
        // Nothing known of the wallpaper: light icons go by the shade.
        assertFalse(WallpaperStatusIcons.reading(null, emptyList(), null, night = false).underShade)
    }

    @Test
    fun explicitStatusChoicesOverrideTheBackground() {
        fun darkIcons(choice: StatusBarIcons, night: Boolean) =
            SystemBarIcons.lightStatusBar(LauncherPrefs(screen = ScreenPrefs(darkStatusIcons = choice)), night, null) {
                error("Explicit choices should not read the wallpaper")
            }
        assertTrue(darkIcons(StatusBarIcons.LIGHT, night = true))
        assertFalse(darkIcons(StatusBarIcons.DARK, night = false))
        assertTrue(darkIcons(StatusBarIcons.AUTO, night = false))
        assertFalse(darkIcons(StatusBarIcons.AUTO, night = true))
    }

    @Test
    fun navButtonsCanFollowTheStatusBarChoice() {
        val prefs = LauncherPrefs(
            screen = ScreenPrefs(
                darkStatusIcons = StatusBarIcons.WALLPAPER,
                navBarButtons = NavBarButtons.STATUS_BAR
            )
        )
        assertEquals(StatusBarIcons.WALLPAPER, SystemBarIcons.navChoice(prefs))
        assertEquals(StatusBarIcons.DARK, SystemBarIcons.navChoice(prefs.withScreen {
            copy(navBarButtons = NavBarButtons.DARK)
        }))
    }

    // Nebula: until another choice is made, both bars follow what is under
    // them, not light or dark mode.
    @Test
    fun barsDefaultToWhatIsUnderThem() {
        assertEquals(StatusBarIcons.WALLPAPER, LauncherPrefs().screen.darkStatusIcons)
        assertEquals(NavBarButtons.WALLPAPER, LauncherPrefs().screen.navBarButtons)
        assertEquals(NavBarButtons.AUTO, NavBarButtons.fromName("SOMETHING_ELSE"))
    }

    // Light mode, a dark wallpaper, nothing changed: light icons, where the
    // theme's dark ones were black on black (Android 9 seen).
    @Test
    fun inLightModeTheDefaultReadsADarkWallpaper() {
        val prefs = LauncherPrefs()
        assertFalse(
            SystemBarIcons.lightBar(prefs.screen.darkStatusIcons, false, prefs.screen.transparentStatus) { false }
        )
        assertFalse(
            SystemBarIcons.lightBar(SystemBarIcons.navChoice(prefs), false, prefs.screen.transparentNav) { false }
        )
        // And a pale one still gets dark icons.
        assertTrue(
            SystemBarIcons.lightBar(prefs.screen.darkStatusIcons, false, prefs.screen.transparentStatus) { true }
        )
    }

    // Light mode on a pale wallpaper, a black drawer or search window over
    // it (Black and graphite): light icons over the panel.
    @Test
    fun theDefaultReadsADarkPanelOverAPaleWallpaper() {
        val prefs = LauncherPrefs()
        assertFalse(
            SystemBarIcons.lightBar(prefs.screen.darkStatusIcons, false, true, surfaceDarkIcons = false) { true }
        )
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
