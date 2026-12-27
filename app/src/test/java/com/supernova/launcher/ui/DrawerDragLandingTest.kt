package com.supernova.launcher.ui

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.DrawerDragLanding.Over
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// What letting go of an app or folder held in the drawer's list does.
class DrawerDragLandingTest {

    private fun landing(over: Over, changedTab: Boolean = false, merging: Boolean = false, moved: Boolean = false) =
        DrawerDragLanding.of(over, changedTab, merging, moved)

    // On its way to a tab bar the item passes rows, which move: let go on a
    // tab before the hold, that became a custom order.
    @Test
    fun letGoOnATabTooSoonItGoesBack() {
        assertEquals(DrawerDragLanding.BACK, landing(Over.TAB, moved = true))
        assertEquals(DrawerDragLanding.BACK, landing(Over.TAB, merging = true, moved = true))
    }

    @Test
    fun onceTheTabShowsItGoesThereFromTheTabOrItsList() {
        assertEquals(DrawerDragLanding.TAB, landing(Over.TAB, changedTab = true, moved = true))
        assertEquals(DrawerDragLanding.TAB, landing(Over.LIST, changedTab = true))
    }

    @Test
    fun onTheDockItGoesThere() {
        assertEquals(DrawerDragLanding.DOCK, landing(Over.DOCK, moved = true))
        assertEquals(DrawerDragLanding.DOCK, landing(Over.DOCK, changedTab = true))
    }

    @Test
    fun onADockWithNoRoomItGoesBack() {
        assertEquals(DrawerDragLanding.BACK, landing(Over.FULL_DOCK, moved = true))
        assertEquals(DrawerDragLanding.BACK, landing(Over.FULL_DOCK, changedTab = true, moved = true))
    }

    @Test
    fun inTheListItMergesReordersOrStays() {
        assertEquals(DrawerDragLanding.MERGE, landing(Over.LIST, merging = true, moved = true))
        assertEquals(DrawerDragLanding.ORDER, landing(Over.LIST, moved = true))
        assertEquals(DrawerDragLanding.BACK, landing(Over.LIST))
    }

    // The list scrolling up under a finger near its top went back and forth
    // between two rows.
    @Test
    fun whileTheListScrollsTheRowOnlyGoesThatWay() {
        assertTrue(DrawerDragLanding.follows(from = 5, to = 4, scrolling = -30))
        assertFalse(DrawerDragLanding.follows(from = 4, to = 5, scrolling = -30))
        assertTrue(DrawerDragLanding.follows(from = 4, to = 5, scrolling = 30))
        assertFalse(DrawerDragLanding.follows(from = 5, to = 4, scrolling = 30))
        assertTrue(DrawerDragLanding.follows(from = 4, to = 5, scrolling = 0))
        assertTrue(DrawerDragLanding.follows(from = 5, to = 4, scrolling = 0))
    }

    // A folder made in the Work tab, or with a private space app, was stored
    // and never shown.
    @Test
    fun onlyWhatAFolderCanShowJoinsOne() {
        val mail = LaunchableApp("mail", "mail.M", "Mail")
        val secret = LaunchableApp("bank", "bank.B", "Bank", privateSpace = true)
        assertTrue(DrawerDragLanding.joins(listsFolders = true, held = mail, onto = mail))
        assertTrue(DrawerDragLanding.joins(listsFolders = true, held = mail, onto = null))
        assertFalse(DrawerDragLanding.joins(listsFolders = false, held = mail, onto = mail))
        assertFalse(DrawerDragLanding.joins(listsFolders = true, held = mail, onto = secret))
        assertFalse(DrawerDragLanding.joins(listsFolders = true, held = secret, onto = null))
        assertFalse(DrawerDragLanding.joins(listsFolders = true, held = null, onto = mail))
    }
}
