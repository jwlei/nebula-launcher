package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerTabSlotTest {

    @Test
    fun workComesAfterEveryGroupTab() {
        assertEquals(
            listOf(
                DrawerTabSlot.All, DrawerTabSlot.Group("Games"), DrawerTabSlot.Group("Social"),
                DrawerTabSlot.Work, DrawerTabSlot.Private
            ),
            DrawerTabSlot.order(all = true, groups = listOf("Games", "Social"), work = true, private = true)
        )
    }

    private fun withAllAt(place: Int, all: Boolean = true) =
        DrawerTabSlot.order(all, groups = listOf("Games", "Social"), work = true, private = false, allAt = place)

    @Test
    fun allMovedStandsAmongTheGroupTabsAndNeverPastWork() {
        val games = DrawerTabSlot.Group("Games")
        val social = DrawerTabSlot.Group("Social")
        assertEquals(listOf(games, DrawerTabSlot.All, social, DrawerTabSlot.Work), withAllAt(1))
        assertEquals(listOf(games, social, DrawerTabSlot.All, DrawerTabSlot.Work), withAllAt(2))
        // A place from when there were more tabs.
        assertEquals(withAllAt(2), withAllAt(5))
    }

    @Test
    fun aPlaceForAllChangesNothingWhileItIsHidden() {
        assertEquals(
            listOf(DrawerTabSlot.Group("Games"), DrawerTabSlot.Group("Social"), DrawerTabSlot.Work),
            withAllAt(1, all = false)
        )
    }

    @Test
    fun withAllHiddenTheFirstGroupTabLeads() {
        assertEquals(
            listOf(DrawerTabSlot.Group("Games"), DrawerTabSlot.Work),
            DrawerTabSlot.order(all = false, groups = listOf("Games"), work = true, private = false)
        )
    }

    @Test
    fun withNoGroupsWorkSitsNextToAll() {
        assertEquals(
            listOf(DrawerTabSlot.All, DrawerTabSlot.Work),
            DrawerTabSlot.order(all = true, groups = emptyList<String>(), work = true, private = false)
        )
    }
}
