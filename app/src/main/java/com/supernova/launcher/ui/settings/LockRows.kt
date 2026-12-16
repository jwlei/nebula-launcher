package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel

// Nebula (K1): the locks as rows, so search finds them: the home screen's
// layout (desktopLocked) and its relock (desktopAutoRelock), which edit
// mode's panel had alone (EditLockedPanel), and the drawer's order
// (DrawerExtras.locked). The main list's Lock home and Lock drawer
// (LockButtons) stay as shortcuts to the same values.
internal object LockRows {

    fun home(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.lock_home_layout,
        get = { it.desktopLocked },
        set = { viewModel.set(Pref.desktopLocked, it) },
        subtitle = R.string.lock_home_layout_summary
    ).searchableBy(R.string.lock_home_layout_keywords)

    fun relock(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.desktop_auto_relock,
        get = { it.desktopAutoRelock },
        set = { viewModel.set(Pref.desktopAutoRelock, it) },
        subtitle = R.string.desktop_auto_relock_on
    ).nested()

    fun drawer(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.lock_drawer_order,
        get = { DrawerExtras.of(it).locked },
        set = { on ->
            val extras = DrawerExtras.of(viewModel.state.value.prefs)
            viewModel.set(Pref.drawerExtras, extras.copy(locked = on).encode())
        },
        subtitle = R.string.lock_drawer_order_summary
    ).searchableBy(R.string.lock_drawer_order_keywords)
}
