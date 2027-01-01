package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.NewApps
import com.jwlei.nebula.data.TopRowPins

// Nebula: what each of the drawer's tabs lists, by the tab's key (DrawerDockTabs;
// null is All). For the drawer (DrawerController) and for the screen in small on
// its Arrangement and Spacing pages (DrawerListSample), so the two never differ.
// hiddenShown: Show hidden apps is on for now: All lists the hidden apps alone.
internal class DrawerTabList(
    private val viewModel: LauncherViewModel,
    private val hiddenShown: () -> Boolean = { false }
) {

    // Whether the tab lists the hidden apps alone for now: no folders, no
    // favorites row, and no order of its own to change.
    fun onlyHidden(tab: String?): Boolean = tab == null && hiddenShown()

    // A tab's apps, those in its folders too.
    fun apps(tab: String?): List<LaunchableApp> = when (tab) {
        null -> if (onlyHidden(tab)) viewModel.appsHidden() else viewModel.appsOnAll()
        // Paused work apps give way to the card that turns them back on.
        DrawerDockTabs.WORK -> if (viewModel.workPaused()) emptyList() else viewModel.workApps()
        DrawerDockTabs.PRIVATE -> viewModel.privateApps()
        NewApps.NEW_TAB -> viewModel.newApps()
        else -> viewModel.tabGroup(tab)?.let(viewModel::appsOnTab).orEmpty()
    }

    // Its folders: the main list's own (a tab that takes its apps out of there
    // takes its folders too) or the ones a tab holds (TabFolders), each while
    // it, or a folder in it, has an app. One in the tab's dock is there. All
    // can have its folders hidden (AllFolders).
    fun folders(tab: String?): List<DrawerGroup> {
        val prefs = viewModel.state.value.prefs
        val hidden = tab == null && AllFolders.of(prefs, viewModel.allBesideTabs()) == AllFolders.HIDDEN
        if (hidden || onlyHidden(tab)) return emptyList()
        val dock = DrawerExtras.of(prefs).dock
        val held = if (tab == null) {
            viewModel.drawerFoldersFor(null)
        } else {
            viewModel.tabGroup(tab)?.let(viewModel::drawerFoldersFor)
        }
        return held.orEmpty()
            .filterNot { dock.enabled && dock.holds(tab, DrawerDock.folderKey(it.id)) }
            .filter(viewModel::drawerFolderHasContent)
    }

    // The apps beside its folders, in the order of prefs. On the main list
    // that is every app, but for those left to their folders (AllList). In a
    // tab, the apps of the folders it shows are in them, not beside them as
    // well, unless the folder is set so (looseInTab). A hidden app shown for
    // now is never left to a folder: those list visible apps only, so it would
    // show nowhere and could never be unhidden from the drawer (#137).
    fun beside(tab: String?, folders: List<DrawerGroup>, prefs: LauncherPrefs): List<LaunchableApp> {
        val left = when {
            onlyHidden(tab) -> emptySet()
            tab == null -> viewModel.leftToFolders()
            else -> folders.filterNot { it.looseInTab }.flatMapTo(mutableSetOf()) { it.members }
        }
        val apps = if (left.isEmpty()) apps(tab) else apps(tab).filterNot { viewModel.hiddenKey(it) in left }
        return sorted(apps, prefs)
    }

    // The view model lists apps in All's sort: in the tab's, where it has another.
    fun sorted(apps: List<LaunchableApp>, prefs: LauncherPrefs): List<LaunchableApp> =
        if (prefs.drawer.drawerSort == viewModel.state.value.prefs.drawer.drawerSort) apps
        else viewModel.sortedApps(apps, prefs.drawer.drawerSort)

    // How it goes by its letters.
    fun letters(prefs: LauncherPrefs) = DrawerLetterList(prefs) { sorted(viewModel.visibleApps(), prefs) }

    // Whether it has the favorites row: All, and with Show on at Every tab the
    // others, but for the private space's, whose apps it never shows.
    fun hasRow(tab: String?, prefs: LauncherPrefs): Boolean = prefs.drawer.drawerFrequentRow && !onlyHidden(tab) &&
        (tab == null || (tab != DrawerDockTabs.PRIVATE && DrawerExtras.of(prefs).topRow.perTab))

    // What that row takes its apps from: the ones listed, in its folders too.
    fun rowPool(tab: String?): Set<LaunchableApp> = apps(tab).toHashSet().apply {
        tab?.let(viewModel::tabGroup)?.let(viewModel::drawerFoldersFor).orEmpty()
            .forEach { addAll(viewModel.drawerFolderBadgeApps(it, viewModel.drawerFolderApps(it))) }
    }

    // As many as its rows hold: the pinned apps, then the newest.
    fun row(tab: String?, prefs: LauncherPrefs, columns: Int): List<LaunchableApp> =
        viewModel.topRowApps(prefs, columns, tab) { rowPool(tab) }

    // The pinned apps the list leaves to that row (TopRowPins.leftOut), which
    // has room for so many.
    fun leftToRow(tab: String?, prefs: LauncherPrefs, columns: Int, places: Int): Set<String> {
        val topRow = DrawerExtras.of(prefs).topRow
        if (topRow.keepInList || !hasRow(tab, prefs)) return emptySet()
        return topRow.forTab(tab).leftOut(row(tab, prefs, columns).map(TopRowPins::keyOf), places)
    }
}

private fun LauncherViewModel.tabGroup(tab: String): DrawerGroup? = drawerTabGroups().firstOrNull { it.id == tab }

// The main list's apps: all but those a tab took out of it.
private fun LauncherViewModel.appsOnAll(): List<LaunchableApp> {
    val all = if (workTabActive()) visibleApps().filterNot { it.work } else visibleApps()
    val isolated = isolatedTabKeys()
    return if (isolated.isEmpty()) all else all.filterNot { hiddenKey(it) in isolated }
}

// The hidden apps Show hidden apps lists, wherever else they belong: a tab, a
// folder or the work profile. Not the locked ones (AppLock).
internal fun LauncherViewModel.appsHidden(): List<LaunchableApp> =
    HiddenMark.only(appsForPicking(), state.value.prefs.privacy.hiddenApps, ::hiddenKey)

// A group tab's own apps, and those of its folders that show beside them
// (DrawerGroup.looseInTab), on the tab themselves or not.
private fun LauncherViewModel.appsOnTab(tab: DrawerGroup): List<LaunchableApp> {
    val loose = drawerFoldersFor(tab).filter { it.looseInTab }.flatMap { it.members }
    return appsInGroup(if (loose.isEmpty()) tab else tab.copy(members = tab.members + loose))
}
