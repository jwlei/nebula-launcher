package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.RecentSearches
import com.jwlei.nebula.ui.SearchAppTab
import com.jwlei.nebula.ui.SearchBarConfig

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
        prefs.search.searchCalculator, prefs.search.searchContacts, prefs.search.searchContactCards,
        prefs.search.searchFolders,
        prefs.search.searchCards, prefs.search.searchAppsOneRow, prefs.search.searchWeb,
        prefs.search.searchWebProvider, prefs.search.searchChips, providers(prefs),
        finds(prefs)
    )

    private fun ofEmpty(prefs: LauncherPrefs): List<Any?> =
        listOf(prefs.search.searchRecentApps, RecentSearches.kept(prefs), prefs.search.searchWindowHint)

    private companion object {
        val parts = mapOf<SearchPart, (LauncherPrefs) -> Any?>(
            SearchPart.CALCULATION to { it.search.searchCalculator },
            SearchPart.CONTACT to { listOf(it.search.searchContacts, it.search.searchContactCards) },
            SearchPart.FOLDER to { it.search.searchFolders },
            SearchPart.CARD to { it.search.searchCards },
            SearchPart.APPS to { it.search.searchAppsOneRow },
            SearchPart.WEB to {
                listOf(it.search.searchWeb, it.search.searchWebProvider, it.search.searchChips, providers(it))
            },
            SearchPart.FINDS to { finds(it).let { of -> listOf(of.actions, of.phoneSettings) } },
            SearchPart.TOP_HIT to { finds(it).let { of -> listOf(of.topCard, of.topShortcuts) } },
            SearchPart.SHORTCUT to { it.search.searchShortcuts },
            SearchPart.RECENT to { RecentSearches.kept(it) }
        )

        fun finds(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.search.searchBarConfig).finds

        // The user's own, kept with the bars' setup too.
        fun providers(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.search.searchBarConfig).providers
    }
}

// Nebula: what one of the page's settings puts in the search window.
internal enum class SearchPart { CALCULATION, CONTACT, FOLDER, CARD, APPS, WEB, FINDS, TOP_HIT, SHORTCUT, RECENT }
