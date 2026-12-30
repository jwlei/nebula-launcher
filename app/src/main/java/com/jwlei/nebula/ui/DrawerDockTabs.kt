package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.NewApps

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

    // Those of the tabs the bar holds now.
    fun shown(tabs: DrawerTabSet.Tabs, groups: List<String>): List<String?> =
        listOf<String?>(null).filter { tabs.all } + groups.filter { tabs.groups } +
            listOfNotNull(
                WORK.takeIf { tabs.work }, PRIVATE.takeIf { tabs.private }, NewApps.NEW_TAB.takeIf { tabs.new }
            )

    // Whether the tab bar moves from one of these tabs to another: it stands
    // over the dock (DrawerBarsOverDock), which some of them have and others
    // don't.
    fun moveBar(prefs: LauncherPrefs, shown: List<String?>): Boolean {
        val dock = DrawerExtras.of(prefs).dock
        if (!dock.perTab || DrawerPiece.TABS !in DrawerStack.overDock(prefs)) return false
        return shown.map { tab -> dock.entriesFor(tab).any { !DrawerDock.isGap(it) } }.distinct().size > 1
    }

    // All first, wherever it stands in the bar, or last while it is hidden:
    // the first is a tab that shows. The group tabs count with the bar off too, so their
    // docks are there once it is back.
    fun keys(prefs: LauncherPrefs, groups: List<String>, work: Boolean, private: Boolean): List<String?> {
        val others = groups + listOfNotNull(WORK.takeIf { work }, PRIVATE.takeIf { private })
        return if (DrawerTabSet.hidesAll(prefs, groups.isNotEmpty())) others + null else listOf<String?>(null) + others
    }
}
