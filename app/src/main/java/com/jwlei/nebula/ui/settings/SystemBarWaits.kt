package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.NavBarButtons

// Nebula: when the icon colour of the status bar or the navigation bar has
// nothing to match: its bar is hidden, or not transparent, and so black.
// The status bar's is still needed while the navigation bar's buttons take
// it (Same as status bar).
internal object SystemBarWaits {

    fun statusHidden(prefs: LauncherPrefs): Boolean = prefs.screen.hideStatusBar && !navTakesStatus(prefs)

    fun statusOpaque(prefs: LauncherPrefs): Boolean = !prefs.screen.transparentStatus && !navTakesStatus(prefs)

    fun navOpaque(prefs: LauncherPrefs): Boolean = !prefs.screen.transparentNav

    private fun navTakesStatus(prefs: LauncherPrefs): Boolean =
        prefs.screen.navBarButtons == NavBarButtons.STATUS_BAR && prefs.screen.transparentNav
}
