package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.search.SearchChip
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// With web search off, no search offers a way off the phone.
class WebSearchOffTest {

    private val picked = LauncherPrefs(searchChips = SearchChip.encode(SearchChip.defaults))

    @Test
    fun webSearchIsOnUntilTurnedOff() {
        assertTrue(LauncherPrefs().searchWeb)
        assertTrue(SearchMarks.hasProviders(picked))
    }

    @Test
    fun offHidesThePickedProvidersToo() {
        assertFalse(SearchMarks.hasProviders(picked.copy(searchWeb = false)))
    }

    // D1: off on the drawer bar keeps the drawer's searches on the phone
    // while the home bar still searches the web.
    @Test
    fun eachBarHasItsOwnWebSearch() {
        val drawerOff = applied(picked, WebSearch.barWrites(picked, SearchOrigin.DRAWER_BAR, false))
        assertFalse(WebSearch.on(drawerOff, SearchOrigin.DRAWER_BAR))
        assertTrue(WebSearch.on(drawerOff, SearchOrigin.DESKTOP_BAR))
        assertTrue(WebSearch.on(drawerOff, SearchOrigin.OTHER))
        // The drawer's session: no providers, no web row.
        assertFalse(SearchMarks.hasProviders(WebSearch.session(drawerOff, SearchOrigin.DRAWER_BAR)))
        assertTrue(SearchMarks.hasProviders(WebSearch.session(drawerOff, SearchOrigin.DESKTOP_BAR)))
    }

    // A gesture's search follows the Search page; the bars keep what they had.
    @Test
    fun theSearchPagesSwitchIsForTheOtherSearches() {
        val off = applied(picked, WebSearch.otherWrites(picked, false))
        assertFalse(WebSearch.on(off, SearchOrigin.OTHER))
        SearchOrigin.entries.filter { it != SearchOrigin.OTHER }.forEach { assertTrue(WebSearch.on(off, it)) }
        // Every bar starts at what web search was before it had its own.
        val wasOff = picked.copy(searchWeb = false)
        SearchOrigin.entries.forEach { assertFalse(WebSearch.on(wasOff, it)) }
    }

    @Test
    fun theEngineRowsWaitUntilNoSearchReachesTheWeb() {
        val off = picked.copy(searchWeb = false)
        val onlyFeed = applied(off, WebSearch.barWrites(off, SearchOrigin.FEED_BAR, true))
        assertTrue(WebSearch.anyOn(onlyFeed))
        assertFalse(WebSearch.anyOn(off))
    }

    private fun applied(prefs: LauncherPrefs, writes: List<com.supernova.launcher.data.PrefWrite<*>>) =
        com.supernova.launcher.data.LauncherPreferences.applied(prefs, writes)
}
