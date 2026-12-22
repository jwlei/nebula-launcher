package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// A Folder widget's own folder after Select apps (OwnFolderApps): what is
// ticked is in it, and what the list couldn't show is never dropped.
class FolderWidgetPickerTest {

    private val listed = listOf("0/a/A", "0/b/B", "0/c/C", "0/d/D")

    private fun after(before: List<String>, vararg ticked: String) =
        OwnFolderApps.after(before, listed, BooleanArray(listed.size) { listed[it] in ticked })

    @Test
    fun aNewFolderHasItsTickedAppsInTheListsOrder() {
        assertEquals(listOf("0/b/B", "0/d/D"), after(emptyList(), "0/d/D", "0/b/B"))
    }

    @Test
    fun aNewFolderWithNothingTickedIsEmpty() {
        assertEquals(emptyList<String>(), after(emptyList()))
    }

    @Test
    fun theFoldersOwnOrderIsKeptAndNewAppsGoLast() {
        assertEquals(
            listOf("0/d/D", "0/b/B", "0/a/A", "0/c/C"),
            after(listOf("0/d/D", "0/b/B"), "0/a/A", "0/b/B", "0/c/C", "0/d/D")
        )
    }

    @Test
    fun anUntickedAppLeaves() {
        assertEquals(listOf("0/d/D"), after(listOf("0/d/D", "0/b/B"), "0/d/D"))
    }

    @Test
    fun anAppTheListDoesNotHaveStaysInItsPlace() {
        assertEquals(
            listOf("0/b/B", "0/hidden/H", "0/c/C"),
            after(listOf("0/b/B", "0/hidden/H", "0/a/A"), "0/b/B", "0/c/C")
        )
        assertEquals(listOf("0/hidden/H"), after(listOf("0/hidden/H", "0/a/A")))
    }

    @Test
    fun theSameAppInAnotherProfileIsAnotherApp() {
        assertEquals(listOf("10/a/A", "0/a/A"), after(listOf("10/a/A"), "0/a/A"))
    }
}
