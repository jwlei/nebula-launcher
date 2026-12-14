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
}
