package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.NestedFolders

// Nebula: Add to > Existing folder in a home or dock app's menu: the folders
// on the home screen and in the dock, and a tap moves the app into one, as a
// drop on it does. The drawer's is ExistingFolder.
class ExistingHomeFolder(private val context: Context, private val viewModel: LauncherViewModel) {

    fun offered(): Boolean = open().isNotEmpty()

    private fun open(): List<LauncherItem> =
        viewModel.state.value.let { NestedFolders.onHome(it.model.items, dock = it.prefs.dock.dockEnabled) }

    // name, icon: as the home screen shows the folder. onPick: the one tapped.
    fun pick(name: (LauncherItem) -> String, icon: (LauncherItem) -> Drawable?, onPick: (LauncherItem) -> Unit) {
        val folders = open()
        if (folders.isEmpty()) return
        val look = PickerLook.of(context, viewModel.state.value.prefs)
        val icons = folders.map { folder -> icon(folder)?.let { PickSheet.PickIcon(it) } }
        PickSheet(look, context.getString(R.string.add_to_existing_folder), folders.map(name), icons)
            .one { index -> onPick(folders[index]) }
    }
}
