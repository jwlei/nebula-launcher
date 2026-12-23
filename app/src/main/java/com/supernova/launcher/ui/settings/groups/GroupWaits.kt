package com.supernova.launcher.ui.settings.groups

import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ItemSettingToggleBinding
import com.supernova.launcher.databinding.PageGroupEditBinding
import com.supernova.launcher.ui.DrawerMemory
import com.supernova.launcher.ui.DrawerTabBar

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
}

// The page's switches that do nothing now, greyed with the reason.
internal fun PageGroupEditBinding.bindWaits(prefs: LauncherPrefs, tab: Boolean) {
    groupKeep.waitFor(GroupWaits.keep(prefs, tab), R.string.group_keep_in_list_summary)
    groupDefault.waitFor(GroupWaits.defaultTab(prefs), R.string.group_default_tab_summary)
}

// The switch greyed, its reason in place of its summary, as a list page greys
// a row (SettingsAdapter); with no reason, as it always is.
private fun ItemSettingToggleBinding.waitFor(reason: Int?, summary: Int) {
    settingSubtitle.setText(reason ?: summary)
    settingSubtitle.isVisible = true
    val alpha = if (reason == null) 1f else WAITING_ALPHA
    settingTitle.alpha = alpha
    settingSwitch.alpha = alpha
    settingSwitch.isEnabled = reason == null
    root.isEnabled = reason == null
}

private const val WAITING_ALPHA = 0.38f
