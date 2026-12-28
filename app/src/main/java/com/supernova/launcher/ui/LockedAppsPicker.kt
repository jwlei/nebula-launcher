package com.supernova.launcher.ui

import android.app.Activity
import android.view.WindowManager
import com.supernova.launcher.R
import com.supernova.launcher.data.LabelOrder
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.PrivateKeys

// Nebula: which apps are private (AppLock), ticked in a list, from their
// card's Edit and from Settings > App drawer; past the phone's lock either
// way, as the list names them. A tick applies at once, with Undo in a bar
// (AppChecklist.showLive), as in HiddenAppsPicker. Left with the list open,
// it closes: coming back asks for the lock again. Android can take Settings'
// picture for Recents before that, so while it is open its window is a secure
// one, which on every Android version shows in no picture or screenshot.
object LockedAppsPicker {

    // From Settings. The unlock was for this list alone: back on the home
    // screen, the apps ask for their own.
    fun openLocked(activity: Activity, viewModel: LauncherViewModel) = AppLock.authenticate(activity) {
        AppLock.relock()
        show(activity, viewModel)
    }

    // Every app but the private space's, the private ones ticked: one row an
    // app, as one entry makes them all private (PrivateKeys).
    fun show(activity: Activity, viewModel: LauncherViewModel) {
        val stored = viewModel.state.value.prefs.lockedApps
        // Nebula: a shortcut in the drawer goes with its app.
        val listed = (viewModel.appsForPicking() + viewModel.lockedAppsForCard())
            .filterNot(com.supernova.launcher.data.DrawerShortcuts::isOne)
        val apps = oneEach(listed, stored, viewModel::hiddenKey)
            .sortedWith(LabelOrder.by<LaunchableApp> { it.label })
        val checked = apps.map { PrivateKeys.covers(stored, viewModel.hiddenKey(it)) }.toBooleanArray()
        val look = PickerLook.of(activity, viewModel.state.value.prefs)
        // The set as this list last wrote it: two quick ticks both read the
        // setting before either was stored, and the second undid the first.
        var current = stored
        var searchOn = false
        val live = AppChecklist.Live<LaunchableApp>(
            apply = { app, on ->
                val next = ticked(current, viewModel.hiddenKey(app), on)
                searchOn = PrivateSet.write(viewModel, current, next)
                current = next
            },
            said = { app, on ->
                if (on) {
                    PrivateSet.lockedSaid(activity, app.label, searchOn)
                } else {
                    activity.getString(R.string.app_unlocked, app.label)
                }
            }
        )
        AppChecklist(look, apps, checked, viewModel.appCatalog()::iconFor, LaunchableApp::label)
            .showLive(activity.getString(R.string.locked_apps), live)
            ?.apply {
                window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                closeOnStop()
            }
    }

    // The private apps after one tick: the app in, or every stored entry of
    // it out. Private apps the list did not show (uninstalled) stay.
    fun ticked(locked: Set<String>, key: String, on: Boolean): Set<String> =
        if (on) locked + key else locked - PrivateKeys.sameApp(locked, key)

    // One entry for each app and user: the one stored as private if any,
    // else the first.
    fun <T> oneEach(apps: List<T>, stored: Set<String>, key: (T) -> String): List<T> =
        apps.groupBy { PrivateKeys.appOf(key(it)) }.values
            .map { same -> same.firstOrNull { key(it) in stored } ?: same.first() }
}
