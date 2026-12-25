package com.supernova.launcher.data

import com.supernova.launcher.ui.FolderPreviewStyle
import kotlinx.serialization.Serializable

// Nebula: how the apps in a folder's icon are arranged: a style, or the first
// app larger than the rest, which on the Folders page is a switch that takes
// every style's place (Prioritize first icon). One value, so a folder's own
// (FolderLook.iconApps) is over both (#13).
@Serializable
data class FolderArrangement(
    val style: FolderPreviewStyle = FolderPreviewStyle.GRID,
    val firstLarger: Boolean = false
) {
    companion object {
        val FIRST_LARGER = FolderArrangement(firstLarger = true)

        // All a folder can be given.
        val CHOICES: List<FolderArrangement> =
            listOf(FIRST_LARGER) + FolderPreviewStyle.entries.map { FolderArrangement(it) }

        // The Folders page's.
        fun of(prefs: LauncherPrefs): FolderArrangement =
            if (prefs.folderPrioritizeFirst) FIRST_LARGER else FolderArrangement(prefs.folderPreviewStyle)
    }
}
