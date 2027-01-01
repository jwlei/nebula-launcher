package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.DesktopLock
import com.jwlei.nebula.ui.DrawerLock
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.LockedLook
import com.jwlei.nebula.ui.OneLock
import com.jwlei.nebula.ui.PadlockPlace
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula (K1): the locks as rows, for search and Changed settings alone: the
// home screen's layout (desktopLocked) and the drawer (DrawerExtras.locked,
// DrawerLock), each with a relock of its own (Lock). No page lists them, as
// the two buttons of the same names (LockButtons) are their place: open leads
// there.
internal object LockRows {

    fun home(context: Context, viewModel: LauncherViewModel, open: (Lock) -> Unit): SettingItem = SettingItem.Toggle(
        R.string.lock_home_layout,
        get = { it.home.desktopLocked },
        set = { DesktopLock.setByHand(viewModel, it) },
        subtitleText = { about(context, it, R.string.lock_home_layout_summary) }
    ).describedBy(R.string.lock_home_layout_summary).keptAt { open(Lock.HOME) }

    // While they are one lock each says so, as the other goes with it.
    private fun about(context: Context, prefs: LauncherPrefs, own: Int): CharSequence =
        context.getString(if (OneLock.on(prefs)) R.string.one_lock else own)

    // Its place is the menu of the lock's button, which open brings up: search
    // and Changed settings list it, the page doesn't.
    fun relock(viewModel: LauncherViewModel, lock: Lock, open: (Lock) -> Unit): SettingItem = SettingItem.Toggle(
        R.string.desktop_auto_relock,
        get = lock::relocks,
        set = { lock.setRelock(viewModel, it) },
        subtitle = lock.summary
    ).nested(level = 0, partOf = lock.row).keptAt { open(lock) }

    // General settings' Locks: what both locks share. shown: the link to Show
    // locked actions, on the long-press menu's page (shown).
    fun group(
        viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows, shown: SettingItem
    ): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_locks),
        SettingItem.Toggle(
            R.string.one_lock,
            get = OneLock::on,
            set = { OneLock.set(viewModel, it) },
            subtitle = R.string.one_lock_summary
        ),
        LockButtons.place(viewModel),
        shown,
        rows.choice(
            R.string.padlock_place, PadlockPlace.entries, { it.menu.padlockPlace }, { EnumLabels.of(it) },
            onPick = { viewModel.set(Pref.padlockPlace, it) }
        )
    )

    // How the menus show what the locks block, or that they leave it out
    // (LockableAction). On the long-press menu's page, whose preview shows it;
    // General settings' Locks leads there (SeeAlso).
    fun shown(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.popup_locked_rows, LockedLook.entries, { it.menu.lockedLook }, { EnumLabels.of(it) },
        onPick = { viewModel.set(Pref.lockedLook, it) }
    )

    // Not a lock, but the other row for arranging the home screen (#20).
    fun blankIcons(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.show_blank_icons,
        get = { DrawerExtras.of(it).showBlankIcons },
        set = { on -> viewModel.editDrawerExtras { copy(showBlankIcons = on) } },
        subtitle = R.string.show_blank_icons_summary
    )

    fun drawer(context: Context, viewModel: LauncherViewModel, open: (Lock) -> Unit): SettingItem = SettingItem.Toggle(
        R.string.lock_drawer_order,
        get = { DrawerExtras.of(it).locked },
        set = { on -> DrawerLock.setByHand(viewModel, on) },
        subtitleText = { about(context, it, R.string.lock_drawer_order_summary) }
    ).describedBy(R.string.lock_drawer_order_summary).keptAt { open(Lock.DRAWER) }
}
