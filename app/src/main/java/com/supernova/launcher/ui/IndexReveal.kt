package com.supernova.launcher.ui

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the apps Search by index (IndexSearchPanel) lists beyond the ones
// that always show: the hidden ones, and the Private apps (AppLock), here
// "locked", once the phone's lock is passed. The menu of its app drawer
// button (IndexMenu) shows them, and puts them away again.
data class IndexReveal(val hidden: Boolean = false, val locked: Boolean = false) {

    val any: Boolean get() = hidden || locked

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

    // Under their letters, as the panel lists them, so many to a row: in the
    // order they have at the moment, as a launch moves an order by use.
    fun letters(viewModel: LauncherViewModel, columns: Int): List<Pair<String, LetterApps>> =
        IndexLetters.of(apps(viewModel), viewModel.state.value.prefs, columns, viewModel::sortedApps)

    companion object {
        // What the menu has a row for. The private apps always need it: a list
        // that named them unasked would give away what the lock keeps.
        fun offered(prefs: LauncherPrefs) = IndexReveal(
            hidden = prefs.hiddenApps.isNotEmpty() && !SurfaceSpacing.alwaysFindsHidden(prefs),
            locked = prefs.lockedApps.isNotEmpty()
        )
    }
}
