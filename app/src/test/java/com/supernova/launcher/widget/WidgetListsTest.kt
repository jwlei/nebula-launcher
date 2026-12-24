package com.supernova.launcher.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A widget's list back in the window is laid out at the row it stood at only
// while its adapter still has that row.
class WidgetListsTest {

    @Test
    fun aListKeepsItsPlaceWhileItsRowIsStillThere() {
        assertTrue(WidgetLists.holdsPlace(first = 0, count = 3))
        assertTrue(WidgetLists.holdsPlace(first = 6, count = 12))
        assertTrue(WidgetLists.holdsPlace(first = 6, count = 7))
    }

    // Twelve items scrolled to the seventh, then an update to five while the
    // page was out of view: the list would ask for the id of a row that is gone.
    @Test
    fun aListThatShrankPastItsRowStartsFromTheTop() {
        assertFalse(WidgetLists.holdsPlace(first = 6, count = 5))
        assertFalse(WidgetLists.holdsPlace(first = 6, count = 6))
    }

    @Test
    fun anEmptyListOrOneWithoutAnAdapterHasNoPlaceToKeep() {
        assertFalse(WidgetLists.holdsPlace(first = 0, count = 0))
        assertFalse(WidgetLists.holdsPlace(first = -1, count = 4))
    }
}
