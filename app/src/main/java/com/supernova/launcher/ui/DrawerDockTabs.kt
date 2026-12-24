package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs

// Nebula: the drawer's tabs by the keys their docks are kept under
// (DrawerDock.scopeOf), for what is done to every tab's dock at once
// (DrawerDock.withPerTab): null is All.
internal object DrawerDockTabs {
    // The Work tab's and the private space's.
    const val WORK = "work"
    const val PRIVATE = "private"

    fun of(viewModel: LauncherViewModel): List<String?> = keys(
        viewModel.state.value.prefs, viewModel.drawerTabGroups().map { it.id },
        work = viewModel.hasWorkApps(), private = viewModel.privateSpace() != null
    )

    // All first, wherever it stands in the bar, or last while it is hidden:
    // the first is a tab that shows. The group tabs count with the bar off too, so their
    // docks are there once it is back.
    fun keys(prefs: LauncherPrefs, groups: List<String>, work: Boolean, private: Boolean): List<String?> {
        val others = groups + listOfNotNull(WORK.takeIf { work }, PRIVATE.takeIf { private })
        return if (DrawerTabSet.hidesAll(prefs, groups.isNotEmpty())) others + null else listOf<String?>(null) + others
    }
}
