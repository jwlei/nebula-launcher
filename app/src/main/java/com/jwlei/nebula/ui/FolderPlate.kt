package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: whether a folder's icon has its background, the plate behind its
// apps (#13). An arrangement that never has one (FolderAppSize.plateless) has
// none whatever this says, and an empty folder always has it
// (FolderIconDrawable).
object FolderPlate {

    // own: a folder's own look; its choice, else the Folders page's.
    fun shown(prefs: LauncherPrefs, own: FolderLook? = null): Boolean =
        own?.iconPlate ?: DrawerExtras.of(prefs).folderIconPlate
}
