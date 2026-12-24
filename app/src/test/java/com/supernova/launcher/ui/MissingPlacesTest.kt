package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// With infinite scroll a page's widgets go from one copy of it to another:
// back on a copy, each lies where it lay among the page's items.
class MissingPlacesTest {

    private val order = listOf("panel", "a", "clock", "b", "list")

    // As the adapter puts them back: one after another, lowest first.
    private fun filled(drawn: List<String>): List<String>? = missingPlaces(order, drawn)?.let { places ->
        drawn.toMutableList().apply { places.forEach { (id, index) -> add(index, id) } }
    }

    @Test
    fun theWidgetsThatWentComeBackInTheirPlaces() {
        assertEquals(mapOf("panel" to 0, "clock" to 2, "list" to 4), missingPlaces(order, listOf("a", "b")))
        assertEquals(order, filled(listOf("a", "b")))
        assertEquals(order, filled(listOf("panel", "a", "b", "list")))
        assertEquals(order, filled(emptyList()))
        assertEquals(order, filled(order))
    }

    @Test
    fun anythingElseOnThePageHasItBuiltAnew() {
        // A resize frame has no id, "gone" left the page, and two traded places.
        assertNull(missingPlaces(order, listOf("a", null, "b")))
        assertNull(missingPlaces(order, listOf("a", "gone", "b")))
        assertNull(missingPlaces(order, listOf("b", "a")))
        assertNull(missingPlaces(order, listOf("a", "a", "b")))
    }
}
