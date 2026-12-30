package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.DesktopLock
import com.jwlei.nebula.ui.DrawerLock
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula (K1): the locks as rows, so search finds them: the home screen's
// layout (desktopLocked) and its relock (desktopAutoRelock), which edit
// mode's panel had alone (EditLockedPanel) and which goes for both, and the drawer
// (DrawerExtras.locked, DrawerLock). The main list's two buttons of the same names
// (LockButtons) stay as shortcuts to the same values.
internal object LockRows {

    fun home(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.lock_home_layout,
        get = { it.home.desktopLocked },
        set = { DesktopLock.setByHand(viewModel, it) },
        subtitle = R.string.lock_home_layout_summary
    )

    // One switch for both locks, under each of them (#42).
    fun relock(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.desktop_auto_relock,
        get = { it.home.desktopAutoRelock },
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
        set = { on -> DrawerLock.setByHand(viewModel, on) },
        subtitle = R.string.lock_drawer_order_summary
    )
}
