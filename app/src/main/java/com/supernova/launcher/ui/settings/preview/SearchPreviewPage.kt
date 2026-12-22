package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.RecentSearches
import com.supernova.launcher.ui.SearchAppTab
import com.supernova.launcher.ui.SearchBarConfig

// Nebula: which state the Search page's preview shows: the window as it
// opens, before anything is typed (its hint, recent apps and recent
// searches), or with a query typed and its results. Picked with its chips,
// and it goes by itself to the one a changed setting is about; a setting
// both show (Search app shortcuts, the window's look) leaves it where it
// is. Pure, for tests.
class SearchPreviewPage {

    var last: LauncherPrefs? = null
        private set
    var typing = true
        private set

    // The floating window's tab over its apps (SearchAppTabs), the one last
    // picked there once it is read (SearchPreview.readTab).
    var tab = SearchAppTab.RECENT

    fun pick(typing: Boolean) {
        this.typing = typing
    }

    fun follow(prefs: LauncherPrefs) {
        val before = last
        last = prefs
        if (before == null || before == prefs) return
        if (ofTyping(before) != ofTyping(prefs)) {
            typing = true
        } else if (ofEmpty(before) != ofEmpty(prefs)) {
            typing = false
        }
    }

    private fun ofTyping(prefs: LauncherPrefs): List<Any?> = listOf(
        prefs.searchCalculator, prefs.searchContacts, prefs.searchContactCards, prefs.searchFolders,
        prefs.searchCards, prefs.searchAppsOneRow, prefs.searchWeb, prefs.searchWebProvider, prefs.searchChips,
        SearchBarConfig.decode(prefs.searchBarConfig).finds
    )

    private fun ofEmpty(prefs: LauncherPrefs): List<Any?> =
        listOf(prefs.searchRecentApps, RecentSearches.kept(prefs), prefs.searchWindowHint)
}
