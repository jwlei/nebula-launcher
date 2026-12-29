package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.ScreenPrefs
import com.jwlei.nebula.data.withScreen
import com.jwlei.nebula.ui.NavBarButtons
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// When the bars' icon colours have nothing to match.
class SystemBarWaitsTest {

    @Test
    fun bothColoursWorkOnTransparentBars() {
        val prefs = LauncherPrefs(screen = ScreenPrefs(transparentStatus = true, transparentNav = true))

        assertFalse(SystemBarWaits.statusOpaque(prefs))
        assertFalse(SystemBarWaits.statusHidden(prefs))
        assertFalse(SystemBarWaits.navOpaque(prefs))
    }

    @Test
    fun aBlackBarsColourWaitsOnTransparent() {
        val prefs = LauncherPrefs(screen = ScreenPrefs(transparentStatus = false, transparentNav = false))

        assertTrue(SystemBarWaits.statusOpaque(prefs))
        assertTrue(SystemBarWaits.navOpaque(prefs))
    }

    @Test
    fun aHiddenStatusBarsColourWaitsOnThatBar() {
        assertTrue(SystemBarWaits.statusHidden(LauncherPrefs(screen = ScreenPrefs(hideStatusBar = true))))
    }

    // Same as status bar: the navigation buttons wear the colour while their
    // own bar is transparent.
    @Test
    fun theStatusBarsColourWorksWhileTheNavigationButtonsTakeIt() {
        val follows = LauncherPrefs(
            screen = ScreenPrefs(
                hideStatusBar = true,
                transparentStatus = false,
                navBarButtons = NavBarButtons.STATUS_BAR,
                transparentNav = true
            )
        )
        assertFalse(SystemBarWaits.statusHidden(follows))
        assertFalse(SystemBarWaits.statusOpaque(follows))

        val black = follows.withScreen { copy(transparentNav = false) }
        assertTrue(SystemBarWaits.statusHidden(black))
        assertTrue(SystemBarWaits.statusOpaque(black))
    }
}
