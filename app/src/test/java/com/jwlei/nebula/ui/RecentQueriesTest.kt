package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.SearchWindowMode
import com.jwlei.nebula.data.withSearch
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentQueriesTest {
    private val window = RecentSearches.keeping(
        LauncherPrefs(search = SearchPrefs(searchWindowMode = SearchWindowMode.WINDOW)), on = true
    )
    private val queries = listOf("maps", "mail", "camera", "bank")

    @Test
    fun windowShowsNewestThreeAndFillsTheGapAfterRemoval() {
        assertEquals(listOf("maps", "mail", "camera"), window.visibleRecentQueries(queries))
        assertEquals(listOf("maps", "camera", "bank"), window.visibleRecentQueries(queries - "mail"))
    }

    @Test
    fun immersiveShowsTheFullHistory() {
        val immersive = window.withSearch { copy(searchWindowMode = SearchWindowMode.IMMERSIVE) }
        assertEquals(queries, immersive.visibleRecentQueries(queries))
    }

    @Test
    fun disabledHistoryShowsNoQueries() {
        assertEquals(
            emptyList<String>(), window.withSearch { copy(searchHistory = false) }.visibleRecentQueries(queries)
        )
    }
}
