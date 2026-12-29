package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withSearch

// Nebula: whether searches are kept, and the kept ones shown: one rule for
// both, apart from whether the keyboard may learn from them.
// It wasn't always: until either switch is used (DrawerExtras.searchHistoryApart),
// as in a setup or a backup from before, searches are kept only where the
// keyboard was let learn as well. searchHistory was on from the start and did
// nothing without that, so it is no sign that anyone asked for a history.
object RecentSearches {

    fun kept(prefs: LauncherPrefs): Boolean =
        prefs.search.searchHistory && (DrawerExtras.of(prefs).searchHistoryApart || !prefs.search.searchPrivateKeyboard)

    // Recent searches turned on or off.
    fun keeping(prefs: LauncherPrefs, on: Boolean): LauncherPrefs = apart(prefs.withSearch {
        copy(searchHistory = on)
    })

    // Keyboard learns from searches turned on or off: what is kept stays as it was.
    fun learning(prefs: LauncherPrefs, on: Boolean): LauncherPrefs =
        apart(prefs.withSearch { copy(searchHistory = kept(prefs), searchPrivateKeyboard = !on) })

    private fun apart(prefs: LauncherPrefs) = DrawerExtras.with(prefs) { copy(searchHistoryApart = true) }

    // The three settings of either switch.
    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.searchHistory, prefs.search.searchHistory),
        PrefWrite(Pref.searchPrivateKeyboard, prefs.search.searchPrivateKeyboard),
        PartWrite.extras(prefs) { copy(searchHistoryApart = true) }
    )
}
