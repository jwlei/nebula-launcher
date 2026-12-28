package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SearchWindowMode
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentQueriesTest {
    private val window = RecentSearches.keeping(LauncherPrefs(searchWindowMode = SearchWindowMode.WINDOW), on = true)
    private val queries = listOf("maps", "mail", "camera", "bank")

    @Test
    fun windowShowsNewestThreeAndFillsTheGapAfterRemoval() {
        assertEquals(listOf("maps", "mail", "camera"), window.visibleRecentQueries(queries))
        assertEquals(listOf("maps", "camera", "bank"), window.visibleRecentQueries(queries - "mail"))
    }

    @Test
    fun immersiveShowsTheFullHistory() {
        val immersive = window.copy(searchWindowMode = SearchWindowMode.IMMERSIVE)
        assertEquals(queries, immersive.visibleRecentQueries(queries))
    }

    @Test
    fun disabledHistoryShowsNoQueries() {
        assertEquals(emptyList<String>(), window.copy(searchHistory = false).visibleRecentQueries(queries))
    }
}
