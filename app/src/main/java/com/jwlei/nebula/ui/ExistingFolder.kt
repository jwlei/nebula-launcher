package com.jwlei.nebula.ui

import android.content.Context
import android.widget.Toast
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.FolderPlaces
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.data.LaunchableApp

// Nebula: Add to > Existing folder in an app's drawer menu: the drawer
// folders the app is not in yet, and a tap puts it in one. New folder
// (NewFolder) is the row beside it.
class ExistingFolder(private val context: Context, private val viewModel: LauncherViewModel) {

    // The folders still open to the app, in the drawer's order.
    fun open(app: LaunchableApp): List<DrawerGroup> =
        viewModel.drawerFolderGroups().filterNot { viewModel.isPicked(GroupPick.App(app), it) }

    fun pick(app: LaunchableApp) {
        val folders = open(app)
        if (folders.isEmpty()) return
        val groups = viewModel.drawerGroups()
        val labels = folders.map { FolderPlaces.fullName(it, groups) }
        val look = PickerLook.of(context, viewModel.state.value.prefs)
        PickSheet(look, context.getString(R.string.add_to_existing_folder), labels).one { index ->
            val folder = folders[index]
            viewModel.setGroupMembership(folder.id, mapOf(GroupPick.App(app) to true))
            PillToast.makeText(context, context.getString(R.string.added_to_folder, folder.name), Toast.LENGTH_SHORT)
                .show()
        }
    }
}
