package com.supernova.launcher.ui

import android.app.Activity
import android.content.Context
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the private apps (AppLock) where the launcher itself would give
// them away: a setting that empties their list, a widget that names apps.
object PrivateApps {

    // Before the list is emptied by something other than its own picker
    // (Reset to default, a restored backup): the phone's lock first, as
    // taking an app off the list asks. With no private apps, or no lock to
    // ask for, straight on. The unlock was for this alone: back on the home
    // screen, the apps ask for their own (a restore can bring some in).
    fun beforeClearing(activity: Activity, prefs: LauncherPrefs, go: () -> Unit) {
        if (prefs.lockedApps.isEmpty() || !AppLock.hasScreenLock(activity)) {
            go()
        } else {
            AppLock.authenticate(activity) {
                AppLock.relock()
                go()
            }
        }
    }

    // The packages private in any profile: what a widget of the launcher's
    // own (Screen time, Media) leaves out, as it names an app by package
    // alone and shows on the home screen with nothing unlocked.
    fun packages(context: Context): Set<String> = packages(context.appGraph.preferences.latest?.lockedApps.orEmpty())

    // The keys are "userSerial/package/class".
    fun packages(locked: Set<String>): Set<String> =
        locked.mapNotNull { key -> key.split('/').getOrNull(1)?.takeIf { it.isNotEmpty() } }.toSet()
}
