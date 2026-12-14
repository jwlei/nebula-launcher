package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs

// Nebula: whether searches are kept, and the kept ones shown: one rule for
// both, so none show while the keyboard is in private mode.
object RecentSearches {
    fun kept(prefs: LauncherPrefs): Boolean = prefs.searchHistory && !prefs.searchPrivateKeyboard
}
