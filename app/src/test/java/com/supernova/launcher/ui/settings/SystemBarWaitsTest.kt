package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.NavBarButtons
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// When the bars' icon colours have nothing to match.
class SystemBarWaitsTest {

    @Test
    fun bothColoursWorkOnTransparentBars() {
        val prefs = LauncherPrefs(transparentStatus = true, transparentNav = true)

        assertFalse(SystemBarWaits.statusOpaque(prefs))
        assertFalse(SystemBarWaits.statusHidden(prefs))
        assertFalse(SystemBarWaits.navOpaque(prefs))
    }

    @Test
    fun aBlackBarsColourWaitsOnTransparent() {
        val prefs = LauncherPrefs(transparentStatus = false, transparentNav = false)

        assertTrue(SystemBarWaits.statusOpaque(prefs))
        assertTrue(SystemBarWaits.navOpaque(prefs))
    }

    @Test
    fun aHiddenStatusBarsColourWaitsOnThatBar() {
        assertTrue(SystemBarWaits.statusHidden(LauncherPrefs(hideStatusBar = true)))
    }

    // Same as status bar: the navigation buttons wear the colour while their
    // own bar is transparent.
    @Test
    fun theStatusBarsColourWorksWhileTheNavigationButtonsTakeIt() {
        val follows = LauncherPrefs(
            hideStatusBar = true, transparentStatus = false,
            navBarButtons = NavBarButtons.STATUS_BAR, transparentNav = true
        )
        assertFalse(SystemBarWaits.statusHidden(follows))
        assertFalse(SystemBarWaits.statusOpaque(follows))

        val black = follows.copy(transparentNav = false)
        assertTrue(SystemBarWaits.statusHidden(black))
        assertTrue(SystemBarWaits.statusOpaque(black))
    }
}
