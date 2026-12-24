package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The All tab's place among the group tabs, kept as the tabs before it, and
// the name and icon it can be given.
class AllTabTest {

    private val arranged = AllTab().withOrder(listOf("games", "social", AllTab.ID, "travel"))

    @Test
    fun aDragLeavesAllWhereItWasDropped() {
        assertEquals(2, arranged.placeAmong(listOf("games", "social", "travel")))
        assertEquals(0, arranged.withOrder(listOf(AllTab.ID, "games")).placeAmong(listOf("games")))
        assertEquals(0, AllTab().placeAmong(listOf("games", "social")))
    }

    @Test
    fun aTabGoneOnEitherSideLeavesAllBetweenItsNeighbours() {
        assertEquals(1, arranged.placeAmong(listOf("social", "travel")))
        assertEquals(2, arranged.placeAmong(listOf("games", "social")))
        // Undo brings the tab back before All, and a new tab comes after it.
        assertEquals(2, arranged.placeAmong(listOf("games", "social", "travel", "new")))
    }

    // The bar's drag while All is hidden: there is no All in its order.
    @Test
    fun anOrderWithoutAllLeavesItsPlace() {
        assertEquals(arranged, arranged.withOrder(listOf("travel", "social", "games")))
    }

    @Test
    fun theGroupTabsOfAnOrderKeepItWithoutAll() {
        assertEquals(listOf("b", "a"), AllTab.groupsIn(listOf("b", AllTab.ID, "a")))
    }

    // Its id stands in lists of group ids, so no group may ever decode to it.
    @Test
    fun noGroupCanHaveAllsId() {
        val stored = DrawerGroup("Games", emptySet(), id = AllTab.ID).encode()
        assertFalse(DrawerGroup.decode(stored)?.id == AllTab.ID)
    }

    @Test
    fun thePhoneLanguagesNameIsNotKeptAsAName() {
        assertEquals("Everything", AllTab().named("Everything", standard = "All").name)
        assertEquals("", AllTab(name = "Everything").named("All", standard = "All").name)
        assertEquals("", AllTab(name = "Everything").named("", standard = "All").name)
    }

    @Test
    fun aPickedIconReplacesTheOneBeforeAndNoneTakesItOff() {
        val photo = AllTab(name = "Everything").withIcon(null, null, "cGhvdG8=", raw = true)
        assertTrue(photo.hasCustomIcon)
        val pack = photo.withIcon("pack.id", "ic_all", null)
        assertTrue(pack.hasCustomIcon)
        assertNull(pack.iconBase64)
        assertFalse(pack.iconRaw)
        assertEquals(AllTab(name = "Everything"), pack.withIcon(null, null, null))
    }
}
