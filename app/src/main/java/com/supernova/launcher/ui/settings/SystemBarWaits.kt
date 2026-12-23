package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.NavBarButtons

// Nebula: when the icon colour of the status bar or the navigation bar has
// nothing to match: its bar is hidden, or not transparent, and so black.
// The status bar's is still needed while the navigation bar's buttons take
// it (Same as status bar).
internal object SystemBarWaits {

    fun statusHidden(prefs: LauncherPrefs): Boolean = prefs.hideStatusBar && !navTakesStatus(prefs)

    fun statusOpaque(prefs: LauncherPrefs): Boolean = !prefs.transparentStatus && !navTakesStatus(prefs)

    fun navOpaque(prefs: LauncherPrefs): Boolean = !prefs.transparentNav

    private fun navTakesStatus(prefs: LauncherPrefs): Boolean =
        prefs.navBarButtons == NavBarButtons.STATUS_BAR && prefs.transparentNav
}
