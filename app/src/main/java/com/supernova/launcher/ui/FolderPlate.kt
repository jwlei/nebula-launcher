package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs

// Nebula: whether a folder's icon has its background, the plate behind its
// apps (#13). An arrangement that never has one (FolderAppSize.plateless) has
// none whatever this says, and an empty folder always has it
// (FolderIconDrawable).
object FolderPlate {

    // own: a folder's own look; its choice, else the Folders page's.
    fun shown(prefs: LauncherPrefs, own: FolderLook? = null): Boolean =
        own?.iconPlate ?: DrawerExtras.of(prefs).folderIconPlate
}
