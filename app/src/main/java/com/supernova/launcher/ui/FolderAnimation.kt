package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: how a folder's window comes out of the folder's icon and goes back
// into it (DrawerExtras.folderAnimation), for every folder. Each has an
// opening of its own (FolderOpening).
@kotlinx.serialization.Serializable(with = FolderAnimation.Names::class)
enum class FolderAnimation {
    // The whole window grows out of the icon (FolderReveal), as it always did.
    GROW,

    // The apps in the icon fly to their places in the window (FolderFly).
    FLY,

    // The icon opens to a strip, the strip to the window (FolderUnfold).
    UNFOLD,

    // The apps swing out of the icon one after another (FolderFan).
    FAN;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<FolderAnimation>("FolderAnimation", entries, GROW)

    companion object {
        fun of(prefs: LauncherPrefs): FolderAnimation = DrawerExtras.of(prefs).folderAnimation
    }
}
