package com.supernova.launcher.ui

import android.app.Activity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.ItemChange
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrivateCopies

// Nebula: Make private, from an app's menu. The app's icons on the home
// screen, in the dock and in folders would still show it, so where it has
// any that is said first, with Remove: on every home screen, the one of
// landscape or of another launcher style too. Undo takes back all of it, so a
// mistaken tap needs no trip to Private apps.
internal object MakePrivate {

    // `bar` shows what was done, with what its Undo does.
    fun run(
        activity: Activity,
        viewModel: LauncherViewModel,
        app: LaunchableApp,
        bar: (said: String, undo: () -> Unit) -> Unit
    ) {
        val key = viewModel.hiddenKey(app)
        val searchOn = AppLock.setLocked(viewModel, setOf(key), locked = true)
        val done = { removed: List<ItemChange> ->
            bar(PrivateSet.lockedSaid(activity, app.label, searchOn)) {
                AppLock.setLocked(viewModel, setOf(key), locked = false)
                // Turned on for this app alone, the first private one.
                if (searchOn) viewModel.set(Pref.privateAppsInSearch, false)
                if (removed.isNotEmpty()) viewModel.undoChanges(removed)
            }
        }
        val state = viewModel.state.value
        val left = PrivateCopies.any(state.model, key, viewModel.appCatalog().ownSerial)
        // With the layout locked its icons stay, so nothing is offered (DesktopLock).
        if (!left || state.prefs.desktopLocked) {
            done(emptyList())
        } else {
            askToRemove(activity, app) { remove ->
                if (remove) viewModel.removePrivateCopies(key, done) else done(emptyList())
            }
        }
    }

    // Closed any other way than with Remove, they stay.
    private fun askToRemove(activity: Activity, app: LaunchableApp, answered: (Boolean) -> Unit) {
        var remove = false
        MaterialAlertDialogBuilder(activity.dialogColors())
            .setTitle(activity.getString(R.string.private_copies_title, app.label))
            .setMessage(R.string.private_copies_message)
            .setPositiveButton(R.string.remove) { _, _ -> remove = true }
            .setNegativeButton(R.string.private_copies_keep, null)
            .setOnDismissListener { answered(remove) }
            .showTracked()
    }
}
