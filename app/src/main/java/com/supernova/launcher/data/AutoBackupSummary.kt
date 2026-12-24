package com.supernova.launcher.data

import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.ScreenLayouts
import com.supernova.launcher.modes.homePiece

// Nebula: a home screen and its settings: the ones in use, or those a backup
// holds (LauncherRepository.backupSetup).
class Setup(val model: LauncherModel, stored: LauncherPrefs) {

    // With the grid and dock of the screen the layout is for.
    val prefs: LauncherPrefs = ScreenLayouts.onScreen(stored, model.screen)

    val mode: LauncherMode get() = HomeScreens.mode(prefs)

    // The dock the home screen draws; empty where it draws none.
    val dock: List<LauncherItem>
        get() = if (HomeScreens.onHome(prefs).dockEnabled) {
            model.items.filter { it.container == ContainerType.DOCK && it.rank in 0 until DockRows.slots(prefs) }
                .sortedBy { it.rank }
        } else {
            emptyList()
        }
}

// Nebula: what tells one automatic backup from another, for its card under
// Automatic backups: what is on its home screen and in its drawer, counted.
data class AutoBackupSummary(
    val mode: LauncherMode,
    val pages: Int,
    // Columns and rows; only the grid's home screen is laid out by them.
    val grid: Pair<Int, Int>?,
    // On its pages: a folder is one, whatever it holds.
    val apps: Int,
    val folders: Int,
    val widgets: Int,
    val tabs: Int,
    val drawerFolders: Int,
    val dockEnabled: Boolean,
    // The dock's items left to right by name, null for one not to be named.
    val dock: List<String?>
) {
    // "Phone, Mail, Maps +2": the first few, and how many more there are, the
    // unnamed ones among them. Empty when none can be named.
    val dockLine: String
        get() {
            val named = dock.filterNotNull().take(NAMED)
            val more = dock.size - named.size
            return named.joinToString(", ") + if (named.isNotEmpty() && more > 0) " +$more" else ""
        }

    companion object {
        private const val NAMED = 5

        // unnamed: the apps (SkippedApps.unnamed) no card may name.
        fun of(setup: Setup, unnamed: Set<String>): AutoBackupSummary {
            val placed = setup.model.items.filter { it.container == ContainerType.WORKSPACE && it.homePiece == null }
            val groups = setup.prefs.drawerGroups.mapNotNull(DrawerGroup::decode)
            return AutoBackupSummary(
                mode = setup.mode,
                pages = setup.model.pageCount.coerceAtLeast(1),
                grid = (setup.prefs.gridCols to setup.prefs.gridRows).takeIf { setup.mode == LauncherMode.GRID },
                apps = placed.count { it.itemType == ItemType.APP || it.itemType == ItemType.SHORTCUT },
                folders = placed.count { it.itemType == ItemType.FOLDER },
                widgets = placed.count { it.itemType == ItemType.WIDGET },
                tabs = groups.count { it.type == DrawerGroupType.TAB },
                drawerFolders = groups.count { it.type == DrawerGroupType.FOLDER },
                dockEnabled = HomeScreens.onHome(setup.prefs).dockEnabled,
                dock = setup.dock.map { item ->
                    item.givenName.trim().takeUnless { it.isEmpty() || item.isIn(unnamed) }
                }
            )
        }
    }
}

// Whether the item is of one of these apps ("userSerial/package/class").
internal fun LauncherItem.isIn(unnamed: Set<String>): Boolean {
    val app = packageName ?: widgetProvider?.substringBefore('/') ?: return false
    return PrivateKeys.covers(unnamed, "$userSerial/$app/")
}
