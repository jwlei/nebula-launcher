package com.supernova.launcher.ui

import android.app.Activity
import com.supernova.launcher.data.LauncherPrefs

// Nebula: Private apps (AppLock) by package. What comes from a private app
// without being its icon is behind the lock as the app is: a shortcut of its
// (which opens it, and whose name can be a chat's), one of its activities
// placed as an icon, and its notifications' text in an icon's menu. A
// private app is kept by its user, package and class; these only know the
// user and the package, so one private app in a package covers all of it.
object PackageLock {

    fun locks(prefs: LauncherPrefs, userSerial: Long, packageName: String?): Boolean =
        packageName != null && prefs.lockedApps.any { it.startsWith("$userSerial/$packageName/") }

    // Whether an icon's menu leaves the package's shortcuts and
    // notifications out: until the unlock, for as long as that holds.
    fun hides(prefs: LauncherPrefs, userSerial: Long, packageName: String?): Boolean =
        locks(prefs, userSerial, packageName) && !AppLock.unlocked()

    // True when the package is private and locked: the phone's lock is
    // asked for and `open` runs after it, so the caller stops there.
    fun guard(
        activity: Activity,
        viewModel: LauncherViewModel,
        userSerial: Long,
        packageName: String?,
        open: () -> Unit
    ): Boolean {
        if (!hides(viewModel.state.value.prefs, userSerial, packageName)) return false
        AppLock.authenticate(activity) {
            open()
            AppLock.closed()
        }
        return true
    }
}
