package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: Folder settings' Darken behind folders on and Blur behind folders on
// (DrawerExtras.folderDimIn, folderBlurIn): over which of the two an open
// folder darkens what is behind it, and over which it blurs it (FolderBehind).
@kotlinx.serialization.Serializable(with = FolderBehindIn.Names::class)
enum class FolderBehindIn {
    BOTH,
    HOME,
    DRAWER;

    fun appliesOver(over: FolderOver): Boolean = when (this) {
        BOTH -> true
        HOME -> over == FolderOver.HOME
        DRAWER -> over == FolderOver.DRAWER
    }

    object Names : SettingEnumSerializer<FolderBehindIn>("FolderBehindIn", entries, BOTH)

    companion object {
        fun ofDim(prefs: LauncherPrefs): FolderBehindIn = DrawerExtras.of(prefs).folderDimIn

        fun ofBlur(prefs: LauncherPrefs): FolderBehindIn = DrawerExtras.of(prefs).folderBlurIn
    }
}

// Nebula: what an open folder lies over. It goes by what is on screen, not by
// where the folder is kept: a home folder that search finds over the drawer is
// over the drawer, a drawer folder opened from a Folder widget over the home
// screen. A folder inside another opens over the same as the outer one.
enum class FolderOver {
    HOME,
    DRAWER;

    companion object {
        fun of(drawerShown: Boolean): FolderOver = if (drawerShown) DRAWER else HOME
    }
}
