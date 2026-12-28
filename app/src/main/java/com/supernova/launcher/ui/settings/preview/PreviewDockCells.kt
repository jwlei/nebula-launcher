package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.data.fitting
import com.supernova.launcher.data.layered
import com.supernova.launcher.data.opensOnSwipe
import com.supernova.launcher.data.spanOf
import com.supernova.launcher.data.spots
import com.supernova.launcher.data.waiting
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: what the App drawer preview's dock holds: the user's own entries
// for the tab it shows, as many as the dock fits and the rest counted for
// its "+n" (data/DrawerDockCells, DrawerController.updateDock). Null while
// that tab's dock is empty; the preview then shows a few apps, so the
// dock's look shows before anything is put in it.
internal object PreviewDockCells {

    // icon null: a cell left empty, or a widget's `span` cells (the preview
    // draws no widget).
    // key: the entry's own (DrawerDock), which the Edit sheet finds its item by.
    class Cell(val label: CharSequence, val icon: Drawable?, val span: Int = 1, val key: String? = null)

    class Shown(val cells: List<Cell>, val more: Int)

    fun of(context: Context, viewModel: LauncherViewModel, dock: DrawerDock, tab: String?, columns: Int): Shown? {
        val keys = dock.entriesFor(tab).ifEmpty { return null }
        val look = Look(context, viewModel, dock)
        // Widgets have no row in its list, so none in the count.
        val more = dock.waiting(tab, columns).count { DrawerDock.widgetOf(it) == null }
        val shown = if (dock.layered(tab)) onTop(dock, tab, columns) else keys.take(dock.fitting(keys, columns))
        return Shown(shown.map { key -> key?.let(look::cell) ?: EMPTY }, more)
    }

    private val EMPTY = Cell("", null)

    // Where some lie over each other, the top one with an icon in each
    // column: a widget isn't drawn here, so what is under it shows.
    private fun onTop(dock: DrawerDock, tab: String?, columns: Int): List<String?> {
        val icons = dock.spots(tab).filter { it.end <= columns && DrawerDock.widgetOf(it.key) == null }
        return List(columns) { column -> icons.lastOrNull { column in it.column until it.end }?.key }
    }

    private class Look(context: Context, private val viewModel: LauncherViewModel, private val dock: DrawerDock) {
        private val catalog = viewModel.appCatalog()
        private val apps = viewModel.appsForPicking().associateBy(viewModel::hiddenKey)
        private val folders = viewModel.drawerFolderGroups().associateBy { it.id }
        private val icons = ItemIcons(context, viewModel)

        fun cell(key: String): Cell = (app(key) ?: folder(key) ?: shortcut(key))
            ?.let { Cell(it.label, it.icon, key = key) }
            ?: Cell("", null, DrawerDock.widgetOf(key)?.let { dock.spanOf(key) } ?: 1)

        private fun app(key: String): Cell? =
            DrawerDock.appOf(key)?.let(apps::get)?.let { Cell(it.label, catalog.cachedIcon(it) ?: catalog.iconFor(it)) }

        private fun folder(key: String): Cell? = DrawerDock.folderOf(key)?.let(folders::get)?.let { group ->
            val members = viewModel.drawerFolderApps(group)
            // A swipe-to-open folder wears its first app's icon until it has
            // its own, or is set to show its preview.
            val shows = FolderLooks.swipeIcon(viewModel.state.value.prefs, viewModel.groupFolderLook(group.id))
            val covered = dock.opensOnSwipe(key) && !group.hasCustomIcon && shows == SwipeIcon.FIRST_APP
            val first = members.firstOrNull()?.takeIf { covered }
            Cell(group.shownLabel, first?.let(catalog::iconFor) ?: icons.drawerFolderIcon(group, members))
        }

        // Its own icon, else its app's, as the dock draws it.
        private fun shortcut(key: String): Cell? = DrawerDock.shortcutOf(key)?.let { (serial, pkg, id) ->
            val own = catalog.shortcutsFor(pkg, serial).firstOrNull { it.id == id }?.let(catalog::shortcutIcon)
            val app = apps.values.firstOrNull { it.packageName == pkg && it.userSerial == serial }
            Cell(dock.names[key].orEmpty(), own ?: app?.let(catalog::iconFor))
        }
    }
}
