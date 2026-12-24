package com.supernova.launcher.ui.settings.groups

import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ItemSettingToggleBinding
import com.supernova.launcher.databinding.PageGroupEditBinding
import com.supernova.launcher.ui.DrawerMemory
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.DrawerTabSet

// Nebula: why a switch on a tab's or folder's own page does nothing now, as
// the text that says so, or null while it works.
internal object GroupWaits {

    // A tab takes its apps out of the main list only while there is a bar to
    // reach it from (LauncherViewModel.isolatedTabKeys); a folder always does.
    fun keep(prefs: LauncherPrefs, tab: Boolean): Int? =
        R.string.needs_drawer_tab_bar.takeIf { tab && prefs.drawerTabBar == DrawerTabBar.NONE }

    // The drawer opens on the default tab unless it reopens on the last one.
    fun defaultTab(prefs: LauncherPrefs): Int? =
        keep(prefs, tab = true) ?: R.string.needs_tab_not_remembered.takeIf { DrawerMemory.of(prefs).keepsTab }

    // Nor can it open on All while the bar leaves All out: it takes the first
    // tab there is (DrawerTabSet.opensOn). groups: there is a group tab.
    fun defaultAll(prefs: LauncherPrefs, groups: Boolean): Int? =
        defaultTab(prefs) ?: R.string.needs_all_tab_shown.takeIf { DrawerTabSet.hidesAll(prefs, groups) }

    // With no bar there is none to leave All out of.
    fun hideAll(prefs: LauncherPrefs): Int? = keep(prefs, tab = true)
}

internal fun PageGroupEditBinding.bindWaits(prefs: LauncherPrefs, tab: Boolean) {
    groupKeep.waitFor(GroupWaits.keep(prefs, tab), R.string.group_keep_in_list_summary)
    groupDefault.waitFor(GroupWaits.defaultTab(prefs), R.string.group_default_tab_summary)
}

// All's page (AllTabPage), while there is a group tab.
internal fun PageGroupEditBinding.bindAllWaits(prefs: LauncherPrefs) {
    groupDefault.waitFor(GroupWaits.defaultAll(prefs, groups = true), R.string.group_default_tab_summary)
    groupHideAll.waitFor(GroupWaits.hideAll(prefs), R.string.drawer_hide_all_tab_summary)
}

// As a list page greys a row (SettingsAdapter), the reason as its summary.
private fun ItemSettingToggleBinding.waitFor(reason: Int?, summary: Int) {
    settingSubtitle.setText(reason ?: summary)
    settingSubtitle.isVisible = true
    val alpha = if (reason == null) 1f else WAITING_ALPHA
    settingTitle.alpha = alpha
    settingSwitch.alpha = alpha
    settingSwitch.isEnabled = reason == null
    root.isEnabled = reason == null
}

internal const val WAITING_ALPHA = 0.38f
