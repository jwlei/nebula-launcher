package com.supernova.launcher.data

// Nebula: which categories make a smart folder when they are made again. The
// least number of apps is for a new one: a folder already in the drawer stays
// while its category has any app, or losing one would make it vanish at the
// next pass, which any app install starts.
object SmartFolderKeep {

    fun keeps(apps: Int, exists: Boolean, minApps: Int): Boolean = apps >= minApps || (exists && apps > 0)
}
