package com.jwlei.nebula.ui.settings.groups

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerMemory
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.DrawerTabSet

// Nebula: why a switch on a tab's or folder's own page does nothing now, as
// the text that says so, or null while it works.
internal object GroupWaits {

    // A tab takes its apps out of the main list only while there is a bar to
    // reach it from (LauncherViewModel.isolatedTabKeys); a folder always can.
    // A folder on a tab that does (byItsTab) has nothing left to hide.
    fun hideInAll(prefs: LauncherPrefs, tab: Boolean, byItsTab: Boolean = false): Int? = when {
        byItsTab -> R.string.group_hidden_by_tab
        tab -> noBar(prefs)
        else -> null
    }

    private fun noBar(prefs: LauncherPrefs): Int? =
        R.string.needs_tab_bar_on.takeIf { prefs.drawer.drawerTabBar == DrawerTabBar.NONE }

    // The drawer opens on the default tab unless it reopens on the last one.
    fun defaultTab(prefs: LauncherPrefs): Int? =
        noBar(prefs) ?: R.string.needs_no_remembered_tab.takeIf { DrawerMemory.of(prefs).keepsTab }

    // Nor can it open on All while the bar leaves All out: it takes the first
    // tab there is (DrawerTabSet.opensOn). groups: there is a group tab.
    fun defaultAll(prefs: LauncherPrefs, groups: Boolean): Int? =
        defaultTab(prefs) ?: R.string.needs_all_tab_shown.takeIf { DrawerTabSet.hidesAll(prefs, groups) }

    // With no bar there is none to leave All out of.
    fun hideAll(prefs: LauncherPrefs): Int? = noBar(prefs)
}

internal const val WAITING_ALPHA = 0.38f
