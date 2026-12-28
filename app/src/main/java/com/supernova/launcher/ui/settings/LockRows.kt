package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DesktopLock
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula (K1): the locks as rows, so search finds them: the home screen's
// layout (desktopLocked) and its relock (desktopAutoRelock), which edit
// mode's panel had alone (EditLockedPanel), and the drawer
// (DrawerExtras.locked, DrawerLock). The main list's two buttons of the same names
// (LockButtons) stay as shortcuts to the same values.
internal object LockRows {

    fun home(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.lock_home_layout,
        get = { it.desktopLocked },
        set = { DesktopLock.setByHand(viewModel, it) },
        subtitle = R.string.lock_home_layout_summary
    )

    fun relock(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.desktop_auto_relock,
        get = { it.desktopAutoRelock },
        set = { viewModel.set(Pref.desktopAutoRelock, it) },
        subtitle = R.string.lock_relock_summary
    ).nested()

    // Not a lock, but the other row for arranging the home screen (#20).
    fun blankIcons(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.show_blank_icons,
        get = { DrawerExtras.of(it).showBlankIcons },
        set = { on -> viewModel.editDrawerExtras { copy(showBlankIcons = on) } },
        subtitle = R.string.show_blank_icons_summary
    )

    fun drawer(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.lock_drawer_order,
        get = { DrawerExtras.of(it).locked },
        set = { on -> viewModel.editDrawerExtras { copy(locked = on) } },
        subtitle = R.string.lock_drawer_order_summary
    )
}
