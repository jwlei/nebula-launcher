package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// The action picker's search looks through every tab, whichever is showing.
class PickerSearchTest {

    private val actions = listOf("Open app drawer", "Open camera")
    private val apps = listOf("Calculator", "Camera", "Spotify")
    private val shortcuts = listOf("Direct dial")

    private fun hits(query: String) = PickerSearch.hits(listOf(actions, apps, shortcuts), query) { listOf(it) }

    @Test
    fun anAppIsFoundFromTheActionsTab() = assertEquals(mapOf(1 to listOf("Spotify")), hits("spotify"))

    @Test
    fun whatIsOnMoreTabsIsListedUnderEach() {
        val found = hits("camera")

        assertEquals(mapOf(0 to listOf("Open camera"), 1 to listOf("Camera")), found)
        assertEquals(listOf(0, 1), found.keys.toList())
    }

    @Test
    fun nothingAnywhereIsNothing() = assertEquals(emptyMap<Int, List<String>>(), hits("xyzzy"))

    // One typo off counts only where no tab has the word itself.
    @Test
    fun aNearMissOnOneTabStaysOutWhenAnotherHasTheWord() {
        val found = PickerSearch.hits(listOf(listOf("Calendar"), listOf("Calculator")), "calc") { listOf(it) }

        assertEquals(mapOf(1 to listOf("Calculator")), found)
    }

    @Test
    fun aShortcutIsFoundByItsAppsNameToo() {
        val names = mapOf("Direct dial" to listOf("Direct dial", "Contacts"))
        val found = PickerSearch.hits(listOf(shortcuts), "contacts") { names.getValue(it) }

        assertEquals(mapOf(0 to shortcuts), found)
    }
}
