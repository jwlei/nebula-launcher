package com.supernova.launcher.ui

import android.app.Activity
import com.supernova.launcher.R
import com.supernova.launcher.data.LabelOrder
import com.supernova.launcher.data.LaunchableApp

// Nebula: which apps are private (AppLock), ticked in a list: from their
// card's Edit and from Settings > App drawer. Past the phone's lock either
// way, as the list names them.
object LockedAppsPicker {

    // From Settings. The unlock was for this list alone: back on the home
    // screen, the apps ask for their own.
    fun openLocked(activity: Activity, viewModel: LauncherViewModel) = AppLock.authenticate(activity) {
        AppLock.relock()
        show(activity, viewModel)
    }

    // Every app but the private space's, the private ones ticked.
    fun show(activity: Activity, viewModel: LauncherViewModel) {
        val apps = (viewModel.appsForPicking() + viewModel.lockedAppsForCard())
            .distinctBy(viewModel::hiddenKey)
            .sortedWith(LabelOrder.by<LaunchableApp> { it.label })
        val keys = apps.map(viewModel::hiddenKey)
        val locked = viewModel.state.value.prefs.lockedApps
        val checked = keys.map { it in locked }.toBooleanArray()
        val look = PickerLook.of(activity, viewModel.state.value.prefs)
        AppChecklist(look, apps, checked, viewModel.appCatalog()::iconFor, LaunchableApp::label)
            .show(activity.getString(R.string.locked_apps)) { ticks ->
                val (on, off) = keys.indices.partition { ticks[it] }
                AppLock.setLocked(viewModel, on.map(keys::get).toSet(), locked = true)
                AppLock.setLocked(viewModel, off.map(keys::get).toSet(), locked = false)
            }
    }
}
