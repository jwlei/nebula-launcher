package com.supernova.launcher.ui

import android.app.Activity
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp

// Nebula: Choose hidden apps, as Choose private apps (LockedAppsPicker): a
// tick hides or shows the app at once, with Undo in a bar, and no Save.
object HiddenAppsPicker {

    fun show(activity: Activity, viewModel: LauncherViewModel) {
        val apps = viewModel.appsForPicking()
        val checked = apps.map(viewModel::isAppHidden).toBooleanArray()
        val look = PickerLook.of(activity, viewModel.state.value.prefs)
        val live = AppChecklist.Live<LaunchableApp>(
            apply = { app, on -> viewModel.setAppHidden(app, on) },
            said = { app, on ->
                activity.getString(if (on) R.string.app_hidden else R.string.app_shown_again, app.label)
            }
        )
        AppChecklist(look, apps, checked, viewModel.appCatalog()::iconFor, LaunchableApp::label)
            .showLive(activity.getString(R.string.hidden_apps), live)
    }
}
