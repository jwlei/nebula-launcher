package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerGroupType
import com.jwlei.nebula.data.DrawerPlaces
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.data.LaunchableApp

// Nebula: an app let go on another in the drawer's list, which makes a folder
// of the two, or on a folder, which takes it in (DrawerReorderDrag). An app
// held a moment too long over either does that as well, so both are said with
// Undo, as a move to a tab is (TabMove). And an app taken out of an open folder
// and let go in the list (DrawerFolderDrag), which leaves the one for the other.
class DrawerFolderDrop(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val undo: DrawerUndo
) {

    // tab: the group tab showing, whose folder it is; null for All.
    fun together(held: LaunchableApp, onto: LaunchableApp, tab: DrawerGroup?) {
        val ontoKey = viewModel.hiddenKey(onto)
        val folder = DrawerGroup(
            context.getString(R.string.folder),
            setOf(ontoKey, viewModel.hiddenKey(held)),
            type = DrawerGroupType.FOLDER,
            keepInMain = false,
            id = DrawerGroup.newId()
        )
        viewModel.addDrawerFolder(folder, tab?.id, onto = ontoKey)
        undo.offer(context.getString(R.string.a11y_folder_created, onto.label)) {
            viewModel.takeBackDrawerFolder(folder.id, tab?.id)
        }
    }

    // Going in makes a smart folder the user's, which stops collecting: its
    // Undo is the folder as it was, not only the app out of it again.
    fun into(held: LaunchableApp, folder: DrawerGroup) {
        val before = viewModel.drawerGroups().firstOrNull { it.id == folder.id } ?: return
        viewModel.setGroupMembership(folder.id, mapOf(GroupPick.App(held) to true))
        undo.offer(context.getString(R.string.added_to_folder, folder.name)) { viewModel.putGroupBack(before) }
    }

    // tab: the group tab showing; null for All.
    fun out(held: LaunchableApp, folder: DrawerGroup, tab: DrawerGroup?) {
        val before = viewModel.drawerGroups().filter { it.id == folder.id || it.id == tab?.id }
        viewModel.takeOutOfFolder(held, folder.id, tab?.id)
        undo.offer(context.getString(R.string.moved_to_tab, tab?.name ?: placeWithout(held, folder))) {
            viewModel.putBackInFolder(before)
        }
    }

    // All, or what keeps the app out of it still: another folder or tab it is in.
    private fun placeWithout(held: LaunchableApp, folder: DrawerGroup): String {
        val key = viewModel.hiddenKey(held)
        val others = viewModel.drawerGroups().filter { key in it.members && it.id != folder.id }.map { it.id }.toSet()
        val inAll = viewModel.drawerPlaces().with(key, others).inAll(key)
        return (inAll as? DrawerPlaces.InAll.LeftOut)?.by
            ?: DrawerTabSet.allName(context, viewModel.state.value.prefs)
    }
}
