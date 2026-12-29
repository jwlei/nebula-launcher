package com.jwlei.nebula.data

import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.theme.ThemeFiles

// Nebula: where two setups differ, by the parts a person would name: what a
// restore of an automatic backup would change (AutoBackupCard).
object SetupChanges {

    enum class Part { HOME, DOCK, DRAWER, LOOK, OTHER }

    // In that order; empty for one and the same.
    fun between(a: Setup, b: Setup): List<Part> = Part.entries.filter { part ->
        when (part) {
            Part.HOME -> home(a) != home(b)
            Part.DOCK -> dock(a) != dock(b)
            Part.DRAWER -> drawer(a) != drawer(b)
            Part.LOOK -> look(a) != look(b)
            // Both in b's look, or a colour that differs would count twice.
            Part.OTHER -> rest(a, b) != rest(b, b)
        }
    }

    private fun home(setup: Setup): List<Any?> {
        val prefs = setup.prefs
        return listOf(
            compared(onPages(setup)),
            setup.model.pageCount, setup.model.defaultPage, setup.mode, prefs.home.gridCols, prefs.home.gridRows
        )
    }

    private fun dock(setup: Setup): List<Any?> {
        val prefs = setup.prefs
        return listOf(
            compared(docked(setup)), prefs.dock.dockEnabled, prefs.dock.dockCount, DockRows.rows(prefs),
            DockRows.shown(prefs), prefs.dock.dockPages
        )
    }

    // Without the names that follow the phone's language, an app's own and a
    // smart folder's: with another language no setup would be as it was.
    internal fun compared(items: List<LauncherItem>): Set<LauncherItem> =
        items.mapTo(HashSet()) { if (it.itemType == ItemType.APP) it.copy(label = "") else it }

    internal fun compared(prefs: LauncherPrefs): Set<DrawerGroup> =
        prefs.drawer.drawerGroups.mapNotNull(DrawerGroup::decode)
            .mapTo(HashSet()) { if (it.smart) it.copy(name = "", id = "", order = 0) else it }

    // All that isn't the dock's.
    internal fun onPages(setup: Setup): List<LauncherItem> {
        val docked = docked(setup).mapTo(HashSet()) { it.id }
        return setup.model.items.filterNot { it.id in docked }
    }

    // The dock's items, and all its folders hold.
    internal fun docked(setup: Setup): List<LauncherItem> {
        val items = setup.model.items
        return items.filter { it.container == ContainerType.DOCK }
            .flatMap { listOf(it) + NestedFolders.contents(items, it.id) }
    }

    // Without whose the drawer dock's widgets are, which only a backup says.
    private fun drawer(setup: Setup): List<Any?> {
        val extras = DrawerExtras.of(setup.prefs)
        return listOf(
            compared(setup.prefs), extras.orders, extras.allTab, extras.dock.enabled, extras.dock.perTab,
            extras.dock.entries, extras.dock.places
        )
    }

    private fun look(setup: Setup): List<Any?> {
        val prefs = setup.prefs
        return listOf(
            ThemeFiles.of(prefs, ""), prefs.colors.themeMode, prefs.icons.iconPack, prefs.icons.iconShape,
            prefs.icons.iconShapeCustom, prefs.icons.themedIcons
        )
    }

    // Everything the parts above leave out, with the look of `like` put on.
    private fun rest(setup: Setup, like: Setup): List<Any?> {
        val theme = ThemeFiles.of(like.prefs, "")
        val dressed = LauncherPreferences.applied(setup.prefs, ThemeFiles.writes(setup.prefs, theme))
        val extras = DrawerExtras.of(dressed)
        val none = LauncherPrefs()
        val left = HomeScreens.withMode(dressed, LauncherMode.GRID)
            .withHome { copy(gridCols = none.home.gridCols, gridRows = none.home.gridRows) }
            .withDock {
                copy(
                    dockEnabled = none.dock.dockEnabled,
                    dockCount = none.dock.dockCount,
                    dockRows = none.dock.dockRows,
                    dockExpandable = none.dock.dockExpandable,
                    dockExpandedRows = none.dock.dockExpandedRows,
                    dockPages = none.dock.dockPages
                )
            }
            .withDrawer { copy(drawerGroups = none.drawer.drawerGroups, drawerExtras = none.drawer.drawerExtras) }
            .withColors { copy(themeMode = none.colors.themeMode) }
            .withIcons {
                copy(
                    iconPack = none.icons.iconPack,
                    iconShape = none.icons.iconShape,
                    iconShapeCustom = none.icons.iconShapeCustom,
                    themedIcons = none.icons.themedIcons
                )
            }
        val dock = extras.dock.copy(
            enabled = false, perTab = false, entries = emptyMap(), places = emptyMap(), providers = emptyMap()
        )
        val model = setup.model
        return listOf(
            left, extras.copy(orders = emptyMap(), allTab = AllTab(), dock = dock),
            model.appOverrides, model.feedCards, model.feedOrder, model.layouts, model.screen, model.screens
        )
    }
}
