package com.supernova.launcher.data

// Nebula: which categories make a smart folder when the smart folders are
// made again. The least number of apps is for making a new one: a smart
// folder already in the drawer stays while its category has any app at all.
// One that had lost an app (uninstalled, or put in a folder of the user's)
// vanished at the next pass, which any app install starts.
object SmartFolderKeep {

    // apps: the category's apps now. exists: a smart folder for it is there.
    fun keeps(apps: Int, exists: Boolean, minApps: Int): Boolean = apps >= minApps || (exists && apps > 0)
}
