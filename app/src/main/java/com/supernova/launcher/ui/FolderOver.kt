package com.supernova.launcher.ui

// Nebula: what an open folder lies over, each with amounts of its own for what
// is behind the folder (FolderBehindEffect). It goes by what is on screen, not
// by where the folder is kept: a home folder that search finds over the drawer
// is over the drawer, a drawer folder opened from a Folder widget over the home
// screen. A folder inside another opens over the same as the outer one.
enum class FolderOver {
    HOME,
    DRAWER;

    companion object {
        fun of(drawerShown: Boolean): FolderOver = if (drawerShown) DRAWER else HOME
    }
}
