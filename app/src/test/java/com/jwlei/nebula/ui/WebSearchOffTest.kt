package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.withPrivacy
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.search.SearchChip
import com.jwlei.nebula.search.WebProvider
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// With web search off, no search offers a way off the phone; with it on, one
// always offers the web, by the engine's mark or by a row.
class WebSearchOffTest {

    private val picked = LauncherPrefs(search = SearchPrefs(searchChips = SearchChip.encode(SearchChip.defaults)))

    @Test
    fun webSearchIsOnUntilTurnedOff() {
        assertTrue(LauncherPrefs().search.searchWeb)
        assertTrue(SearchMarks.hasProviders(picked))
    }

    @Test
    fun offHidesThePickedProvidersToo() {
        assertFalse(SearchMarks.hasProviders(picked.withSearch { copy(searchWeb = false) }))
    }

    @Test
    fun onlyGoogleHasAMarkAndNotWhileItsAppIsPrivate() {
        AppLock.relock()
        val google = picked.withSearch { copy(searchWebProvider = WebProvider.GOOGLE) }
        val private = google.withPrivacy { copy(lockedApps = setOf("0/${SearchChip.GOOGLE.iconPackage}/Main")) }

        assertTrue(SearchMarks.marksEngine(google))
        assertFalse(SearchMarks.marksEngine(private))
        // The other providers' marks are still there, so the row is all there is of it.
        assertTrue(SearchMarks.hasProviders(private))
        assertFalse(SearchMarks.marksEngine(picked.withSearch { copy(searchWebProvider = WebProvider.DUCKDUCKGO) }))
    }
}
