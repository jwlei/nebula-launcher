package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.search.SearchChip
import com.supernova.launcher.search.WebProvider
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// With web search off, no search offers a way off the phone; with it on, one
// always offers the web, by the engine's mark or by a row.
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

    @Test
    fun onlyGoogleHasAMarkAndNotWhileItsAppIsPrivate() {
        AppLock.relock()
        val google = picked.copy(searchWebProvider = WebProvider.GOOGLE)
        val private = google.copy(lockedApps = setOf("0/${SearchChip.GOOGLE.iconPackage}/Main"))

        assertTrue(SearchMarks.marksEngine(google))
        assertFalse(SearchMarks.marksEngine(private))
        // The other providers' marks are still there, so the row is all there is of it.
        assertTrue(SearchMarks.hasProviders(private))
        assertFalse(SearchMarks.marksEngine(picked.copy(searchWebProvider = WebProvider.DUCKDUCKGO)))
    }
}
