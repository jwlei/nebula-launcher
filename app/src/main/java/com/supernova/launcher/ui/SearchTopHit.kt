package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.search.AccentFold

// Nebula: when the best app match becomes the top hit, a card carrying the
// app's own shortcuts: once the query is a few letters and the app's name
// starts with it, accents aside, as the search matches. Shared by the
// window (SearchController.topHit) and its settings preview.
object SearchTopHit {

    const val MIN_CHARS = 3

    fun takes(label: String, query: String): Boolean = query.length >= MIN_CHARS && AccentFold.startsWith(label, query)

    // Off, the best match leads the other apps' tiles, and its shortcuts are
    // found as any app's are.
    fun showsCard(prefs: LauncherPrefs): Boolean = SearchBarConfig.decode(prefs.searchBarConfig).finds.topCard

    // Whether the card carries them: not while Search app shortcuts is off,
    // as in the rest of the list, nor with the card's own switch off.
    fun showsShortcuts(prefs: LauncherPrefs): Boolean =
        prefs.searchShortcuts && SearchBarConfig.decode(prefs.searchBarConfig).finds.topShortcuts
}
