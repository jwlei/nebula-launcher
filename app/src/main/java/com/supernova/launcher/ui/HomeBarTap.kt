package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs

// Nebula: what a tap on the home search bar opens. The app drawer, to type
// in its search bar; the search window where that is a window of its own
// (Search window style), or where the drawer has no bar to type in (#520).
// Pure, for the home screen and for the note about it on the Search page.
object HomeBarTap {

    fun opensDrawer(prefs: LauncherPrefs): Boolean =
        !prefs.searchWindowMode.floats && DrawerSearchRow.hasField(prefs)
}
