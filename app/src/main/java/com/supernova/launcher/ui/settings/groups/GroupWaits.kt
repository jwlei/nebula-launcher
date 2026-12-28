package com.supernova.launcher.ui.settings.groups

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerMemory
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.DrawerTabSet

// Nebula: why a switch on a tab's or folder's own page does nothing now, as
// the text that says so, or null while it works.
internal object GroupWaits {

    // A tab takes its apps out of the main list only while there is a bar to
    // reach it from (LauncherViewModel.isolatedTabKeys); a folder always does.
    fun keep(prefs: LauncherPrefs, tab: Boolean): Int? =
        R.string.needs_tab_bar_on.takeIf { tab && prefs.drawerTabBar == DrawerTabBar.NONE }

    // The drawer opens on the default tab unless it reopens on the last one.
    fun defaultTab(prefs: LauncherPrefs): Int? =
        keep(prefs, tab = true) ?: R.string.needs_no_remembered_tab.takeIf { DrawerMemory.of(prefs).keepsTab }

    // Nor can it open on All while the bar leaves All out: it takes the first
    // tab there is (DrawerTabSet.opensOn). groups: there is a group tab.
    fun defaultAll(prefs: LauncherPrefs, groups: Boolean): Int? =
        defaultTab(prefs) ?: R.string.needs_all_tab_shown.takeIf { DrawerTabSet.hidesAll(prefs, groups) }

    // With no bar there is none to leave All out of.
    fun hideAll(prefs: LauncherPrefs): Int? = keep(prefs, tab = true)
}

internal const val WAITING_ALPHA = 0.38f
