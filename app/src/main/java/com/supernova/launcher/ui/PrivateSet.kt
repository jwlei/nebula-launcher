package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.data.PrivateKeys

// Nebula: a change of the private apps (pref lockedApps) as it is written
// and said, for Make private, its Undo and the Private apps checklist.
object PrivateSet {

    // The private apps from `before` to `after`, in one write. The first
    // private app also turns on Show Private apps in search, the way back
    // to it (PrivateKeys.turnsOnSearch); true when it did, to say so.
    fun write(viewModel: LauncherViewModel, before: Set<String>, after: Set<String>): Boolean {
        val searchOn = PrivateKeys.turnsOnSearch(before, after, viewModel.state.value.prefs.privateAppsInSearch)
        viewModel.setAll(
            listOfNotNull<PrefWrite<*>>(
                PrefWrite(Pref.lockedApps, after),
                PrefWrite(Pref.privateAppsInSearch, true).takeIf { searchOn }
            )
        )
        return searchOn
    }

    // What the bar says when an app became private, and that search now
    // shows Private apps when this turned it on.
    fun lockedSaid(context: Context, label: CharSequence, searchOn: Boolean): String =
        context.getString(if (searchOn) R.string.app_locked_search_on else R.string.app_locked, label)
}
