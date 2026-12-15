package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a folder with colours of its own (FolderLook.style) is drawn as if
// they were the Folder style: the prefs it resolves with carry them in its
// place, so everything that reads the Folder style (the card, its text, its
// border, the colour sheet's preview) needs nothing else.
object FolderOwnStyle {

    fun prefs(prefs: LauncherPrefs, look: FolderLook): LauncherPrefs {
        val own = look.style ?: return prefs
        val config = StyleConfig.decode(prefs.styleConfig).withOwn(SurfaceId.FOLDER, true)
        return prefs.copy(styleConfig = MaterialOverrides.withEdited(config, SurfaceId.FOLDER, own).encode())
    }

    // Its blur, for the card's plate, which reads the shared one otherwise;
    // null for the Folder style's.
    fun blur(look: FolderLook): Int? = look.style?.blur
}
