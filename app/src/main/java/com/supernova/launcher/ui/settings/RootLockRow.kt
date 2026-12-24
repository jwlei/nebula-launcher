package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaDeviceAdmin
import com.supernova.launcher.data.LockMethod
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: Root, a third way to lock the screen (RootLock), apart from the two
// How Nebula locks the screen offers: folded away under Advanced, last on the Gestures
// page. Turned on, it asks for root first and stays off without it.
internal object RootLockRow {

    fun section(context: Context, viewModel: LauncherViewModel, askForRoot: () -> Unit): List<SettingItem> = listOf(
        SettingItem.Accordion(R.string.advanced),
        SettingItem.Toggle(
            R.string.lock_with_root,
            get = { it.lockMethod == LockMethod.ROOT },
            set = { on ->
                val deviceAdmin = SupernovaDeviceAdmin.isActive(context)
                if (on) askForRoot() else viewModel.set(Pref.lockMethod, without(deviceAdmin))
            },
            subtitle = R.string.lock_with_root_summary
        ).searchableBy(R.string.lock_with_root_keywords)
            // One value with How Nebula locks the screen, whose row resets it: in
            // Changed settings once, and never asked for by a reset.
            .resettable(RowReset({ _, _ -> false }) {})
    )

    // The way to lock once root is turned off: device admin where it is
    // granted, as only locking with it asks for that, else the service.
    internal fun without(deviceAdmin: Boolean): LockMethod =
        if (deviceAdmin) LockMethod.DEVICE_ADMIN else LockMethod.ACCESSIBILITY
}
