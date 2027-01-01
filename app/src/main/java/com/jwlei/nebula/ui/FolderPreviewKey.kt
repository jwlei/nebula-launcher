package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.NestedFolders

// What a home or dock folder's icon is drawn from beyond the folder itself:
// its members, and for a folder inside it (#369) that folder's own icon and
// members, as the preview draws them. A page or the dock rebinds a folder
// whose key changed.
object FolderPreviewKey {

    fun of(state: LauncherUiState, folderId: String, depth: Int = 0): String =
        ownLook(state, folderId) + NestedFolders.members(state.model.items, folderId)
            .sortedBy { it.rank }
            .joinToString(",", prefix = "[", postfix = "]") {
                // A shortcut member's Edit changes its tile in the preview.
                "${it.id}:${it.packageName}/${it.className}/${it.shortcutEdit?.hashCode()}" +
                    "/${it.appEdit?.hashCode()}" +
                    PausedIcon.mark(state, it) +
                    // A launcher action's picked icon is kept where a
                    // folder's is, so every member's counts.
                    FolderIconDrawable.customIconKey(it) +
                    if (it.itemType == ItemType.FOLDER && depth == 0) {
                        of(state, it.id, depth + 1)
                    } else {
                        ""
                    }
            }

    // Nebula: the settings a folder's icon is drawn from, for the drawer's
    // dock, whose key holds no whole prefs.
    fun settings(prefs: LauncherPrefs): List<Any?> {
        val extras = DrawerExtras.of(prefs)
        return listOf(
            prefs.folders.folderPreviewStyle, prefs.folders.folderPrioritizeFirst,
            prefs.folders.folderIconShape, prefs.folders.folderIconOutline, prefs.folders.folderMatchWindowColor,
            prefs.folders.folderPlateColor,
            // The window's columns pick the preview's members.
            prefs.folders.folderColumns, prefs.folders.folderMode, prefs.folders.folderIconScale,
            prefs.folders.folderMatchDesktop, prefs.folders.folderLabels, prefs.folders.folderLabelAt,
            extras.folderPage, extras.folderLooks, extras.folderAppSize, extras.folderIconPlate
        )
    }

    // Nebula: the folder's own look too (its Edit sheet: Window opens and
    // the rest). The bound icon opens the folder it was bound with, so a
    // change applied only once the launcher started again.
    private fun ownLook(state: LauncherUiState, folderId: String): String =
        state.model.items.firstOrNull { it.id == folderId }?.folderLook?.hashCode()?.toString().orEmpty()
}
