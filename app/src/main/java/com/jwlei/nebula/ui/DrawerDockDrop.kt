package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.cells
import com.jwlei.nebula.data.withPlaced

// Nebula: what letting go of a drawer dock icon does (DrawerDockDrag.Drop):
// it takes another cell, comes off the dock, or goes into a group's tab. The
// last two are said with Undo, as Remove in its menu and TabMove do; undoing
// a move to a tab takes it out of the tab again too. takeOff: a widget or
// shortcut off the dock, which its menu's Remove does too.
class DrawerDockDrop(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val undo: DrawerUndo,
    private val takeOff: (String) -> Unit
) {

    // tab: the one whose dock it is (DrawerDock.entriesFor).
    fun made(drop: DrawerDockDrag.Drop, tab: String?, columns: Int) {
        val before = DrawerExtras.of(viewModel.state.value.prefs).dock
        val key = drop.key.takeIf { before.holds(tab, it) } ?: return
        if (drop !is DrawerDockDrag.Drop.Place && !DrawerDockDrag.goesFurther(key)) return takeOff(key)
        val rules = DrawerDockPanels.rules(context, viewModel.state.value.prefs)
        viewModel.editDrawerDock {
            if (drop is DrawerDockDrag.Drop.Place) withPlaced(tab, key, drop.to, columns, rules)
            else withRemoved(tab, key)
        }
        when (drop) {
            // On another entry, which stepped aside.
            is DrawerDockDrag.Drop.Place ->
                if (before.cells(tab, columns).getOrNull(drop.to).let { it != null && it != key }) {
                    OverlapHint.tell(context, viewModel)
                }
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
        undo.offer(context.getString(R.string.moved_to_tab, group.name)) {
            putBack(before)
            if (held != true) viewModel.setGroupMembership(group.id, mapOf(pick to false))
        }
    }

    private fun appOf(appKey: String): LaunchableApp? =
        viewModel.appsForPicking().firstOrNull { viewModel.hiddenKey(it) == appKey }

    private fun sayRemoved(before: DrawerDock) {
        if (!UndoBar.afterRemove(viewModel.state.value.prefs)) return
        undo.offer(context.getString(R.string.item_removed)) { putBack(before) }
    }

    private fun putBack(before: DrawerDock) = viewModel.editDrawerDock { before }

    companion object {

        // What a dock entry is to a group: an app or a drawer folder, looked
        // up by its own key or id; null for anything else a dock holds.
        fun pickOf(key: String, app: (String) -> LaunchableApp?, folder: (String) -> DrawerGroup?): GroupPick? =
            DrawerDock.appOf(key)?.let(app)?.let(GroupPick::App)
                ?: DrawerDock.folderOf(key)?.let(folder)?.let(GroupPick::Folder)
    }
}
