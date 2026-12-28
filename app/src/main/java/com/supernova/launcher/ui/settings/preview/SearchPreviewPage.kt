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

    // What the setting changed last is about, null for none or for one that
    // shows whatever else does: the preview at rest shows it and little more.
    internal var about: SearchPart? = null
        private set

    fun pick(typing: Boolean) {
        this.typing = typing
    }

    fun follow(prefs: LauncherPrefs) {
        val before = last
        last = prefs
        if (before == null || before == prefs) return
        // Several at once is no row's change, but a reset or the settings read.
        about = parts.filter { (_, of) -> of(before) != of(prefs) }.keys.singleOrNull()
        if (ofTyping(before) != ofTyping(prefs)) {
            typing = true
        } else if (ofEmpty(before) != ofEmpty(prefs)) {
            typing = false
        }
    }

    private fun ofTyping(prefs: LauncherPrefs): List<Any?> = listOf(
        prefs.searchCalculator, prefs.searchContacts, prefs.searchContactCards, prefs.searchFolders,
        prefs.searchCards, prefs.searchAppsOneRow, prefs.searchWeb, prefs.searchWebProvider, prefs.searchChips,
        providers(prefs),
        finds(prefs)
    )

    private fun ofEmpty(prefs: LauncherPrefs): List<Any?> =
        listOf(prefs.searchRecentApps, RecentSearches.kept(prefs), prefs.searchWindowHint)

    private companion object {
        val parts = mapOf<SearchPart, (LauncherPrefs) -> Any?>(
            SearchPart.CALCULATION to { it.searchCalculator },
            SearchPart.CONTACT to { listOf(it.searchContacts, it.searchContactCards) },
            SearchPart.FOLDER to { it.searchFolders },
            SearchPart.CARD to { it.searchCards },
            SearchPart.APPS to { it.searchAppsOneRow },
            SearchPart.WEB to { listOf(it.searchWeb, it.searchWebProvider, it.searchChips, providers(it)) },
            SearchPart.FINDS to { finds(it).let { of -> listOf(of.actions, of.phoneSettings) } },
            SearchPart.TOP_HIT to { finds(it).let { of -> listOf(of.topCard, of.topShortcuts) } },
            SearchPart.SHORTCUT to { it.searchShortcuts },
            SearchPart.RECENT to { RecentSearches.kept(it) }
        )

        fun finds(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.searchBarConfig).finds

        // The user's own, kept with the bars' setup too.
        fun providers(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.searchBarConfig).providers
    }
}

// Nebula: what one of the page's settings puts in the search window.
internal enum class SearchPart { CALCULATION, CONTACT, FOLDER, CARD, APPS, WEB, FINDS, TOP_HIT, SHORTCUT, RECENT }
