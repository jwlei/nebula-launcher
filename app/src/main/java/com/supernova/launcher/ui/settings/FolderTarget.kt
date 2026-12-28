package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.opensOnSwipe
import com.supernova.launcher.ui.LauncherViewModel

// Nebula (F2): the one folder a Folders page is for: a folder on Home or in
// the dock (its item's id), or a drawer folder (its group's id). It reads and
// writes that folder's own look, wherever it is kept.
sealed class FolderTarget(val id: String) {

    abstract fun look(viewModel: LauncherViewModel): FolderLook

    abstract fun write(viewModel: LauncherViewModel, look: FolderLook)

    // Whether Swipe to open folder is on for it, a drawer folder's in the
    // drawer's dock.
    abstract fun opensOnSwipe(viewModel: LauncherViewModel): Boolean

    // Its name now, for the page's title; null once it is gone.
    abstract fun name(viewModel: LauncherViewModel): String?

    class Placed(id: String) : FolderTarget(id) {
        private fun item(viewModel: LauncherViewModel) =
            viewModel.state.value.model.items.firstOrNull { it.id == id && it.itemType == ItemType.FOLDER }

        override fun look(viewModel: LauncherViewModel): FolderLook = FolderLook.of(item(viewModel)?.folderLook)

        override fun write(viewModel: LauncherViewModel, look: FolderLook) = viewModel.setFolderLook(id, look)

        override fun opensOnSwipe(viewModel: LauncherViewModel): Boolean = item(viewModel)?.swipeToOpen == true

        override fun name(viewModel: LauncherViewModel): String? = item(viewModel)?.label
    }

    class Group(id: String) : FolderTarget(id) {
        override fun look(viewModel: LauncherViewModel): FolderLook = viewModel.groupFolderLook(id)

        override fun write(viewModel: LauncherViewModel, look: FolderLook) = viewModel.setGroupFolderLook(id, look)

        override fun opensOnSwipe(viewModel: LauncherViewModel): Boolean =
            DrawerExtras.of(viewModel.state.value.prefs).dock.opensOnSwipe(DrawerDock.folderKey(id))

        override fun name(viewModel: LauncherViewModel): String? =
            viewModel.drawerGroups().firstOrNull { it.id == id }?.name
    }

    // For the intent that opens the page and the state a recreate keeps.
    fun key(): String = (if (this is Group) GROUP else PLACED) + id

    companion object {
        private const val PLACED = "item:"
        private const val GROUP = "group:"

        fun fromKey(key: String?): FolderTarget? = when {
            key == null -> null
            key.startsWith(PLACED) -> Placed(key.removePrefix(PLACED))
            key.startsWith(GROUP) -> Group(key.removePrefix(GROUP))
            else -> null
        }
    }
}
