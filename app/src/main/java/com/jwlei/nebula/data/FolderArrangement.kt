package com.jwlei.nebula.data

import com.jwlei.nebula.ui.FolderPreviewStyle
import kotlinx.serialization.Serializable

// Nebula: how the apps in a folder's icon are arranged: a style, or the first
// app larger than the rest, which for all folders is kept as a switch that
// takes every style's place (LauncherPrefs.folders.folderPrioritizeFirst). One value,
// so both are picked in one place and a folder's own (FolderLook.iconApps) is
// over both (#13).
@Serializable
data class FolderArrangement(
    val style: FolderPreviewStyle = FolderPreviewStyle.GRID,
    val firstLarger: Boolean = false
) {
    companion object {
        val FIRST_LARGER = FolderArrangement(firstLarger = true)

        // All there are, for every folder or for one.
        val CHOICES: List<FolderArrangement> =
            listOf(FIRST_LARGER) + FolderPreviewStyle.entries.map { FolderArrangement(it) }

        // The Folders page's.
        fun of(prefs: LauncherPrefs): FolderArrangement =
            if (prefs.folders.folderPrioritizeFirst) {
                FIRST_LARGER
            } else {
                FolderArrangement(prefs.folders.folderPreviewStyle)
            }
    }
}
