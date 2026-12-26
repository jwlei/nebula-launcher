package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PartWrite
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite

// Nebula: whether searches are kept, and the kept ones shown: one rule for
// both, apart from whether the keyboard may learn from them.
// It wasn't always: until either switch is used (DrawerExtras.searchHistoryApart),
// as in a setup or a backup from before, searches are kept only where the
// keyboard was let learn as well. searchHistory was on from the start and did
// nothing without that, so it is no sign that anyone asked for a history.
object RecentSearches {

    fun kept(prefs: LauncherPrefs): Boolean =
        prefs.searchHistory && (DrawerExtras.of(prefs).searchHistoryApart || !prefs.searchPrivateKeyboard)

    // Recent searches turned on or off.
    fun keeping(prefs: LauncherPrefs, on: Boolean): LauncherPrefs = apart(prefs.copy(searchHistory = on))

    // Keyboard learns from searches turned on or off: what is kept stays as it was.
    fun learning(prefs: LauncherPrefs, on: Boolean): LauncherPrefs =
        apart(prefs.copy(searchHistory = kept(prefs), searchPrivateKeyboard = !on))

    private fun apart(prefs: LauncherPrefs) = DrawerExtras.with(prefs) { copy(searchHistoryApart = true) }

    // The three settings of either switch.
    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.searchHistory, prefs.searchHistory),
        PrefWrite(Pref.searchPrivateKeyboard, prefs.searchPrivateKeyboard),
        PartWrite.extras(prefs) { copy(searchHistoryApart = true) }
    )
}
