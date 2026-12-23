package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LockMethod
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: Root, a third way to lock the screen (RootLock), apart from the two
// How Nebula locks the screen offers: folded away under Advanced, last on the Gestures
// page. Turned on, it asks for root first and stays off without it.
internal object RootLockRow {

    fun section(viewModel: LauncherViewModel, askForRoot: () -> Unit): List<SettingItem> = listOf(
        SettingItem.Accordion(R.string.advanced),
        SettingItem.Toggle(
            R.string.lock_with_root,
            get = { it.lockMethod == LockMethod.ROOT },
            set = { on -> if (on) askForRoot() else viewModel.set(Pref.lockMethod, LockMethod.ACCESSIBILITY) },
            subtitle = R.string.lock_with_root_summary
        ).searchableBy(R.string.lock_with_root_keywords)
            // One value with How Nebula locks the screen, whose row resets it: in
            // Changed settings once, and never asked for by a reset.
            .resettable(RowReset({ _, _ -> false }) {})
    )
}
