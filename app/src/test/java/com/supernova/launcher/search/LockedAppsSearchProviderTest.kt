package com.supernova.launcher.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LockedAppsSearchProviderTest {

    @Test
    fun theirNameFindsTheRowThatOpensThem() {
        val provider = LockedAppsSearchProvider(label = { "Private apps" }, icon = { null })
        val row = provider.search("priv").single() as SearchResult.Folder
        assertTrue(row.lockedApps)
        assertEquals("Private apps", row.label)
        assertTrue(provider.search("maps").isEmpty())
    }

    @Test
    fun onlyWithItsSwitchOnAndAppsToOpen() {
        assertEquals("Private apps", LockedAppsSearchProvider.shownAs("Private apps", inSearch = true, anyApps = true))
        assertEquals(null, LockedAppsSearchProvider.shownAs("Private apps", inSearch = false, anyApps = true))
        assertEquals(null, LockedAppsSearchProvider.shownAs("Private apps", inSearch = true, anyApps = false))
    }

    @Test
    fun noRowWithoutAny() {
        assertTrue(LockedAppsSearchProvider(label = { null }, icon = { null }).search("private").isEmpty())
    }
}
