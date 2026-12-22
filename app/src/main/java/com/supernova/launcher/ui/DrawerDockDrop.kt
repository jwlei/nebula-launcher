package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.cells
import com.supernova.launcher.data.withPlaced

// Nebula: what letting go of a drawer dock icon does (DrawerDockDrag.Drop):
// it takes another cell, comes off the dock, or goes into a group's tab.
// Off the dock, it says so with Undo, as Remove in its menu does; into a
// tab, as any move to one does (TabMove), and Undo takes it out of the tab
// again too.
class DrawerDockDrop(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    // Where the Undo bar shows, and how far it is raised over the drawer.
    private val root: View,
    private val elevation: Float
) {

    // tab: the one whose dock it is (DrawerDock.entriesFor).
    fun made(drop: DrawerDockDrag.Drop, tab: String?, columns: Int) {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        val before = extras.dock
        val key = before.cells(tab, columns).getOrNull(drop.from) ?: return
        val dock = if (drop is DrawerDockDrag.Drop.Place) {
            before.withPlaced(tab, key, drop.to, columns)
        } else {
            before.withRemoved(tab, key)
        }
        viewModel.set(Pref.drawerExtras, extras.copy(dock = dock).encode())
        when (drop) {
            is DrawerDockDrag.Drop.Place -> Unit
            is DrawerDockDrag.Drop.Off -> sayRemoved(before)
            is DrawerDockDrag.Drop.ToTab -> intoTab(key, drop.tab, before)
        }
    }

    // tab: the tab's tag. All and Work are no groups: dropped there, it only
    // comes off the dock.
    private fun intoTab(key: String, tab: Any, before: DrawerDock) {
        val group = tab as? DrawerGroup
        val pick = pickOf(key, ::appOf) { id -> viewModel.drawerFolderGroups().firstOrNull { it.id == id } }
        if (group == null || pick == null) return sayRemoved(before)
        val held = viewModel.drawerGroups().firstOrNull { it.id == group.id }?.let { viewModel.isPicked(pick, it) }
        viewModel.setGroupMembership(group.id, mapOf(pick to true))
        UndoBar.make(root, context.getString(R.string.moved_to_tab, group.name), elevationPx = elevation) {
            putBack(before)
            if (held != true) viewModel.setGroupMembership(group.id, mapOf(pick to false))
        }.show()
    }

    private fun appOf(appKey: String): LaunchableApp? =
        viewModel.appsForPicking().firstOrNull { viewModel.hiddenKey(it) == appKey }

    private fun sayRemoved(before: DrawerDock) {
        if (!UndoBar.afterRemove(viewModel.state.value.prefs)) return
        UndoBar.make(root, context.getString(R.string.item_removed), elevationPx = elevation) {
            putBack(before)
        }.show()
    }

    private fun putBack(before: DrawerDock) {
        val now = DrawerExtras.of(viewModel.state.value.prefs)
        viewModel.set(Pref.drawerExtras, now.copy(dock = before).encode())
    }

    companion object {

        // What a dock entry is to a group: an app or a drawer folder, looked
        // up by its own key or id; null for anything else a dock holds.
        fun pickOf(key: String, app: (String) -> LaunchableApp?, folder: (String) -> DrawerGroup?): GroupPick? =
            DrawerDock.appOf(key)?.let(app)?.let(GroupPick::App)
                ?: DrawerDock.folderOf(key)?.let(folder)?.let(GroupPick::Folder)
    }
}
