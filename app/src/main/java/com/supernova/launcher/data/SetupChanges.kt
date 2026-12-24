package com.supernova.launcher.data

import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.ui.theme.ThemeFiles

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
        val docked = docked(setup).mapTo(HashSet()) { it.id }
        val prefs = setup.prefs
        return listOf(
            setup.model.items.filterNot { it.id in docked }.toSet(),
            setup.model.pageCount, setup.model.defaultPage, setup.mode, prefs.gridCols, prefs.gridRows
        )
    }

    private fun dock(setup: Setup): List<Any?> {
        val prefs = setup.prefs
        return listOf(
            docked(setup).toSet(), prefs.dockEnabled, prefs.dockCount, DockRows.rows(prefs), prefs.dockPages
        )
    }

    // The dock's items, and all its folders hold.
    private fun docked(setup: Setup): List<LauncherItem> {
        val items = setup.model.items
        return items.filter { it.container == ContainerType.DOCK }
            .flatMap { listOf(it) + NestedFolders.contents(items, it.id) }
    }

    // Without whose the drawer dock's widgets are, which only a backup says.
    private fun drawer(setup: Setup): List<Any?> {
        val extras = DrawerExtras.of(setup.prefs)
        return listOf(
            setup.prefs.drawerGroups, extras.orders, extras.allTab, extras.dock.enabled, extras.dock.perTab,
            extras.dock.entries
        )
    }

    private fun look(setup: Setup): List<Any?> {
        val prefs = setup.prefs
        return listOf(
            ThemeFiles.of(prefs, ""), prefs.themeMode, prefs.iconPack, prefs.iconShape, prefs.iconShapeCustom,
            prefs.themedIcons
        )
    }

    // Everything the parts above leave out, with the look of `like` put on.
    private fun rest(setup: Setup, like: Setup): List<Any?> {
        val theme = ThemeFiles.of(like.prefs, "")
        val dressed = LauncherPreferences.applied(setup.prefs, ThemeFiles.writes(setup.prefs, theme))
        val extras = DrawerExtras.of(dressed)
        val none = LauncherPrefs()
        val left = HomeScreens.withMode(dressed, LauncherMode.GRID).copy(
            gridCols = none.gridCols, gridRows = none.gridRows,
            dockEnabled = none.dockEnabled, dockCount = none.dockCount,
            dockRows = none.dockRows, dockPages = none.dockPages,
            drawerGroups = none.drawerGroups, drawerExtras = none.drawerExtras,
            themeMode = none.themeMode, iconPack = none.iconPack,
            iconShape = none.iconShape, iconShapeCustom = none.iconShapeCustom, themedIcons = none.themedIcons
        )
        val dock = extras.dock.copy(
            enabled = false, perTab = false, entries = emptyMap(), providers = emptyMap()
        )
        val model = setup.model
        return listOf(
            left, extras.copy(orders = emptyMap(), allTab = AllTab(), dock = dock),
            model.appOverrides, model.feedCards, model.feedOrder, model.layouts, model.screen, model.screens
        )
    }
}
