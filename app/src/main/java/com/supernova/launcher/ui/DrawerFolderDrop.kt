package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.data.LaunchableApp

// Nebula: an app let go on another in the drawer's list, which makes a folder
// of the two, or on a folder, which takes it in (DrawerReorderDrag). An app
// held a moment too long over either does that as well, so both are said with
// Undo, as a move to a tab is (TabMove).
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
}
