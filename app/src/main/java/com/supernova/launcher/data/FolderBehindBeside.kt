package com.supernova.launcher.data

import kotlinx.serialization.Serializable

// Nebula: what goes with folderDim, and with folderBehindBlur, in
// DrawerExtras: the prefs are the home screen's amounts, and were both
// places' before each had its own. Read and written by FolderBehindEffect.
@Serializable
data class FolderBehindBeside(
    // The app drawer's, null while it is the same as the home screen's.
    val drawer: Int? = null,
    // What each had before it was turned off, 0 for none.
    val homeWas: Int = 0,
    val drawerWas: Int = 0
)
