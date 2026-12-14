package com.supernova.launcher.ui

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the apps Search by index (IndexSearchPanel) lists beyond the ones
// that always show: the hidden ones, and the Private apps (AppLock), here
// "locked", once the phone's lock is passed. A hold of its app drawer button
// shows them, and puts them away again.
data class IndexReveal(val hidden: Boolean = false, val locked: Boolean = false) {

    val any: Boolean get() = hidden || locked

    // What shows after a hold, with this showing now: everything there is to
    // show, or nothing once any of it does.
    fun afterHold(prefs: LauncherPrefs): IndexReveal {
        val can = holdable(prefs)
        val showing = (hidden && can.hidden) || (locked && can.locked)
        return if (showing) IndexReveal() else can
    }

    fun apps(viewModel: LauncherViewModel): List<LaunchableApp> {
        val prefs = viewModel.state.value.prefs
        val listed = if (hidden || SurfaceSpacing.alwaysFindsHidden(prefs)) {
            viewModel.appsForPicking()
        } else {
            viewModel.visibleApps()
        }
        if (!locked) return listed
        return viewModel.sortedApps(listed + viewModel.lockedAppsForCard(), prefs.drawerSort)
    }

    companion object {
        // What a hold has to show. Never the private apps without one: a list
        // that always named them would give away what the lock keeps.
        fun holdable(prefs: LauncherPrefs) = IndexReveal(
            hidden = prefs.hiddenApps.isNotEmpty() && !SurfaceSpacing.alwaysFindsHidden(prefs),
            locked = prefs.lockedApps.isNotEmpty()
        )
    }
}
