package com.supernova.launcher.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.UserHandle
import android.os.UserManager
import com.supernova.launcher.appGraph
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

    // A "Search with" provider stands for its app by package alone, with no
    // user to go by: private in any profile leaves it out until the unlock.
    fun hidesProvider(prefs: LauncherPrefs?, packageName: String?): Boolean =
        prefs != null && packageName != null && !AppLock.unlocked() &&
            prefs.lockedApps.any { it.substringAfter('/').startsWith("$packageName/") }

    // True when the package is private and locked: the phone's lock is
    // asked for and `open` runs after it, so the caller stops there.
    fun guard(
        activity: Activity,
        viewModel: LauncherViewModel,
        userSerial: Long,
        packageName: String?,
        open: () -> Unit
    ): Boolean = guard(activity, hides(viewModel.state.value.prefs, userSerial, packageName), open)

    private fun guard(
        activity: Activity,
        hidden: Boolean,
        open: () -> Unit,
        asked: LockPrompt = LockPrompt()
    ): Boolean {
        if (!hidden) return false
        AppLock.authenticate(activity, asked) {
            open()
            AppLock.closed()
        }
        return true
    }

    // A start the launcher makes on the user's behalf from an intent, not an
    // icon: a search row (an alarm, a contact, "Open in" an app), a search
    // bar's button (the date's calendar, the store, the assistant), a feed
    // card, a device action. Android hands it to an app, maybe a private
    // one, so the guard is the app's: asked first, `open` runs after it.
    // Only the phone's own profile, as an intent names no other. True when
    // it took over, so the caller stops there.
    fun guardStart(
        context: Context,
        intent: Intent,
        asked: LockPrompt = LockPrompt(),
        open: () -> Unit
    ): Boolean = guardPackage(context, targetOf(context, intent), open, asked)

    // Nebula: guardStart by the app's package, for a start that names no
    // intent to resolve (another app's PendingIntent names only its maker).
    // `asked.refused` runs when nothing will open, for a screen that exists
    // only to make the start (WidgetTapActivity) and closes either way.
    // `user` is the profile the app is in, where the start names it.
    fun guardPackage(
        context: Context,
        packageName: String?,
        open: () -> Unit,
        asked: LockPrompt = LockPrompt(),
        user: UserHandle? = null
    ): Boolean {
        val activity = activityOf(context)
        val prefs = context.appGraph.preferences.latest
        if (activity == null || prefs == null) return false
        val serial = user?.let { context.getSystemService(UserManager::class.java)?.getSerialNumberForUser(it) }
            ?: context.appGraph.catalog.ownSerial
        return guard(activity, hides(prefs, serial, packageName), open, asked)
    }

    // The package an intent opens. One with neither a component nor a
    // package (a link, a legacy shortcut's view or dial intent) names it
    // only once resolved.
    fun targetOf(context: Context, intent: Intent): String? =
        targetOf(intent.component?.packageName, intent.`package`) {
            runCatching {
                context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo?.packageName
            }.getOrNull()
        }

    // Its component's, else the package it is limited to, else the one it
    // resolves to (asked only then, as that asks the system). The chooser
    // ("android") is no app's.
    fun targetOf(component: String?, limitedTo: String?, resolved: () -> String?): String? =
        (component ?: limitedTo ?: resolved())?.takeIf { it != CHOOSER }

    private fun activityOf(context: Context): Activity? {
        var at: Context? = context
        while (at != null && at !is Activity) at = (at as? ContextWrapper)?.baseContext
        return at as? Activity
    }

    private const val CHOOSER = "android"
}
