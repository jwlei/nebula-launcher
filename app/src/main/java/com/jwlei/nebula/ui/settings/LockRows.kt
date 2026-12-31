package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.ui.DesktopLock
import com.jwlei.nebula.ui.DrawerLock
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula (K1): the locks as rows, so search finds them: the home screen's
// layout (desktopLocked) and the drawer (DrawerExtras.locked, DrawerLock),
// each with a relock of its own (Lock). The main list's two buttons of the
// same names (LockButtons) stay as shortcuts to the same locks.
internal object LockRows {

    fun home(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.lock_home_layout,
        get = { it.home.desktopLocked },
        set = { DesktopLock.setByHand(viewModel, it) },
        subtitle = R.string.lock_home_layout_summary
    )

    // Its place is the menu of the lock's button, which open brings up: search
    // and Changed settings list it, the page doesn't.
    fun relock(viewModel: LauncherViewModel, lock: Lock, open: (Lock) -> Unit): SettingItem = SettingItem.Toggle(
        R.string.desktop_auto_relock,
        get = lock::relocks,
        set = { lock.setRelock(viewModel, it) },
        subtitle = lock.summary
    ).nested(level = 0, partOf = lock.row).keptAt { open(lock) }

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
