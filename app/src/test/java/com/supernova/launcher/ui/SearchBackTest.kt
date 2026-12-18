package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// Back in a search, the window's and the drawer's alike: the typed query
// goes first, and only the next Back closes the search.
class SearchBackTest {

    @Test
    fun aQueryIsClearedBeforeTheSearchCloses() {
        var query = "maps"
        val steps = mutableListOf<String>()
        fun clear(): Boolean {
            if (query.isEmpty()) return false
            query = ""
            steps += "cleared"
            return true
        }
        repeat(2) { SearchBack.back(::clear) { steps += "closed" } }
        assertEquals(listOf("cleared", "closed"), steps)
    }

    @Test
    fun anEmptySearchClosesAtOnce() {
        var closed = false
        SearchBack.back({ false }) { closed = true }
        assertEquals(true, closed)
    }
}
