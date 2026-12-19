package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.data.LaunchableApp

// Nebula: an app moved from one drawer tab to another, by a drag held over a
// tab (DrawerReorderDrag) or by Add to > Tab. The group tab it leaves lets
// it go and the one it goes to takes it; All is no group, so going there is
// only leaving, and coming from there only going. Said with Undo.
class TabMove(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    // Where the Undo bar shows, and how far it is raised over the drawer.
    private val root: View,
    private val elevation: Float
) {

    // from, to: a group tab, or null for All.
    fun move(app: LaunchableApp, from: DrawerGroup?, to: DrawerGroup?) {
        val changes = moves(from?.id, to?.id)
        if (changes.isEmpty()) return
        val pick = GroupPick.App(app)
        val groups = viewModel.drawerGroups().associateBy { it.id }
        val before = changes.keys.associateWith { id -> groups[id]?.let { viewModel.isPicked(pick, it) } ?: false }
        changes.forEach { (id, member) -> viewModel.setGroupMembership(id, mapOf(pick to member)) }
        val name = to?.name ?: context.getString(R.string.drawer_all)
        Snackbar.make(root, context.getString(R.string.moved_to_tab, name), UNDO_MS)
            .setAction(R.string.undo) {
                before.forEach { (id, member) -> viewModel.setGroupMembership(id, mapOf(pick to member)) }
            }
            .apply { view.elevation = elevation }
            .show()
    }

    // The menu's Tab row: All and the group tabs, the one the menu was
    // opened in marked; another one picked moves the app there.
    fun pick(app: LaunchableApp, shown: DrawerGroup?) {
        val tabs = listOf<DrawerGroup?>(null) + viewModel.drawerTabGroups()
        val labels = tabs.map { it?.name ?: context.getString(R.string.drawer_all) }
        val at = tabs.indexOfFirst { it?.id == shown?.id }
        val look = PickerLook.of(context, viewModel.state.value.prefs)
        PickSheet(look, context.getString(R.string.move_to_tab), labels).one(at) { index ->
            move(app, shown, tabs[index])
        }
    }

    companion object {
        private const val UNDO_MS = 4000

        // Group id to whether the app is to be in it: out of the one left,
        // into the one gone to; nothing for All, or for staying put.
        fun moves(from: String?, to: String?): Map<String, Boolean> =
            if (from == to) emptyMap()
            else listOfNotNull(from?.let { it to false }, to?.let { it to true }).toMap()
    }
}
