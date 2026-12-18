package com.supernova.launcher.ui

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.os.UserManager
import com.supernova.launcher.appGraph

// Nebula: a widget picked in a widget picker (the home screen's edit sheet,
// the picker sheet a feed card, a stack or a favourite opens) that belongs
// to a private app is added only after the lock, as the app's own Widgets
// row opens the picker only after it (WidgetController.showPickerFor).
// Refused, nothing is added. By the widget's own profile.
object PrivateWidgetPick {

    // True when it took over (the lock is asked for, `add` runs after it),
    // so the caller stops there.
    fun guard(activity: Activity, info: AppWidgetProviderInfo, add: () -> Unit): Boolean {
        val prefs = activity.appGraph.preferences.latest
        val users = activity.getSystemService(UserManager::class.java)
        val serial = info.profile?.let { users?.getSerialNumberForUser(it) } ?: activity.appGraph.catalog.ownSerial
        val hidden = prefs != null && PackageLock.hides(prefs, serial, info.provider?.packageName)
        if (hidden) {
            AppLock.authenticate(activity) {
                add()
                AppLock.closed()
            }
        }
        return hidden
    }
}
