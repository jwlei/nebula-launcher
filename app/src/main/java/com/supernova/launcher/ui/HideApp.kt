package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp

// Nebula: Hide, from an app's menu or a swipe on the A-Z list: where the app
// went, and the way back.
internal object HideApp {

    // host: a view of the window the bar shows in. Raised over the drawer and
    // the search window the app was hidden from: at its own elevation the bar
    // drew under them, and a tap on Undo opened the app beneath (#137).
    fun run(host: View, viewModel: LauncherViewModel, app: LaunchableApp) {
        viewModel.setAppHidden(app, true)
        val said = host.context.getString(R.string.app_hidden, app.label)
        UndoBar.make(host, said, elevationPx = host.dp(UndoBar.OVER_OVERLAYS_DP)) {
            viewModel.setAppHidden(app, false)
        }.show()
    }
}
