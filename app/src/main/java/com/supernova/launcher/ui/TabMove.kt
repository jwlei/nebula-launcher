package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.AllTab
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.data.LaunchableApp

// Nebula: an app moved from one drawer tab to another, by a drag held over a
// tab (DrawerReorderDrag) or by Add to > Tab. All is no group: going there is
// only leaving, and coming from there only going. Said with Undo.
class TabMove(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val undo: DrawerUndo
) {

    // from, to: a group tab, or null for All.
    fun move(app: LaunchableApp, from: DrawerGroup?, to: DrawerGroup?) {
        val changes = moves(from?.id, to?.id)
        if (changes.isEmpty()) return leaveNew(app)
        val pick = GroupPick.App(app)
        val groups = viewModel.drawerGroups().associateBy { it.id }
        val before = changes.keys.associateWith { id -> groups[id]?.let { viewModel.isPicked(pick, it) } ?: false }
        changes.forEach { (id, member) -> viewModel.setGroupMembership(id, mapOf(pick to member)) }
        val name = to?.name ?: DrawerTabSet.allName(context, viewModel.state.value.prefs)
        undo.offer(context.getString(R.string.moved_to_tab, name)) {
            before.forEach { (id, member) -> viewModel.setGroupMembership(id, mapOf(pick to member)) }
        }
    }

    // From the New tab to All, which is no group either: it only leaves New.
    private fun leaveNew(app: LaunchableApp) {
        val name = DrawerTabSet.allName(context, viewModel.state.value.prefs)
        clearNew(listOf(app), context.getString(R.string.moved_to_tab, name))
    }

    // The New tab without these, said with Undo; all of it from its menu.
    fun clearNew(apps: List<LaunchableApp>, said: String) {
        val keys = apps.map(viewModel::hiddenKey).filter { it in viewModel.state.value.newApps }.toSet()
        if (keys.isEmpty()) return
        viewModel.editNewApps { it - keys }
        undo.offer(said) { viewModel.editNewApps { it + keys } }
    }

    // The Tab row on the New tab: nothing marked, and no All while it is hidden.
    fun pickFromNew(app: LaunchableApp) {
        val tabs = listOfNotNull(AllTab.ID.takeUnless { viewModel.allTabHidden() }) + viewModel.drawerTabGroups()
        val prefs = viewModel.state.value.prefs
        val labels = tabs.map { (it as? DrawerGroup)?.name ?: DrawerTabSet.allName(context, prefs) }
        PickSheet(PickerLook.of(context, prefs), context.getString(R.string.move_to_tab), labels).one { index ->
            move(app, null, tabs[index] as? DrawerGroup)
        }
    }

    // The menu's Tab row: All and the group tabs, the one it was opened in marked.
    fun pick(app: LaunchableApp, shown: DrawerGroup?) {
        val tabs = listOf<DrawerGroup?>(null) + viewModel.drawerTabGroups()
        val prefs = viewModel.state.value.prefs
        val labels = tabs.map { it?.name ?: DrawerTabSet.allName(context, prefs) }
        val at = tabs.indexOfFirst { it?.id == shown?.id }
        val look = PickerLook.of(context, prefs)
        PickSheet(look, context.getString(R.string.move_to_tab), labels).one(at) { index ->
            move(app, shown, tabs[index])
        }
    }

    companion object {

        // Group id to whether the app is to be in it; All has none.
        fun moves(from: String?, to: String?): Map<String, Boolean> =
            if (from == to) emptyMap()
            else listOfNotNull(from?.let { it to false }, to?.let { it to true }).toMap()
    }
}
