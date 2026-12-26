package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: what the row under edit mode's page offers, and its dots.
class EditRowStateTest {

    private val second = EditRowState(page = 1, pages = 3, home = 0, locked = false, maxPages = 5)

    @Test
    fun `a page that is not home can be made home, removed and added to`() {
        assertFalse(second.isHome)
        assertTrue(second.homeEnabled)
        assertTrue(second.canRemove)
        assertTrue(second.canAdd)
        assertTrue(second.copy(page = 0).isHome)
    }

    @Test
    fun `the only page stays`() {
        assertFalse(second.copy(page = 0, pages = 1).canRemove)
    }

    @Test
    fun `a locked layout changes nothing but still tells the home page`() {
        val locked = second.copy(page = 0, locked = true)
        assertTrue(locked.isHome)
        assertFalse(locked.homeEnabled)
        assertFalse(locked.canRemove)
        assertFalse(locked.canAdd)
    }

    @Test
    fun `no page past the limit`() {
        assertFalse(second.copy(pages = 5).canAdd)
        assertTrue(second.copy(pages = 4).canAdd)
    }

    @Test
    fun `the add-page slot is no page`() {
        val slot = second.copy(page = 3, home = 3)
        assertTrue(slot.onAddPage)
        assertFalse(slot.isHome)
        assertFalse(slot.homeEnabled)
        assertFalse(slot.canRemove)
        assertTrue(slot.canAdd)
    }

    @Test
    fun `few dots stand at their own spacing`() {
        assertEquals(EditDots(first = 0, count = 3, spacing = 34f), EditDots.of(3, 1, width = 400f, density = 2f))
    }

    @Test
    fun `more dots close up to fit`() {
        assertEquals(EditDots(first = 0, count = 10, spacing = 12f), EditDots.of(10, 4, width = 120f, density = 1f))
    }

    @Test
    fun `too many dots show those around the page in view`() {
        assertEquals(EditDots(first = 34, count = 12, spacing = 10f), EditDots.of(100, 40, width = 120f, density = 1f))
        assertEquals(0, EditDots.of(100, 0, width = 120f, density = 1f).first)
        assertEquals(88, EditDots.of(100, 99, width = 120f, density = 1f).first)
        assertEquals("the slot past the last page", 88, EditDots.of(100, 100, width = 120f, density = 1f).first)
    }

    // While a page is dragged the dots show the pages as they would be.
    @Test
    fun aDraggedPageIsInViewAtItsNewPlaceAndTheHomePageMovesWithIt() {
        val home = EditRowState(page = 1, pages = 4, home = 1, locked = false, maxPages = 9)
        assertEquals(home.copy(page = 3, home = 3), home.withMoved(3))
        val beside = home.copy(home = 2)
        assertEquals(beside.copy(page = 3, home = 1), beside.withMoved(3))
        assertEquals(beside.copy(page = 0), beside.withMoved(0))
        assertEquals(beside, beside.withMoved(1))
    }
}
