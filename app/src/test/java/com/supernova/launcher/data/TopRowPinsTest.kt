package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: the drawer's top row as a favourites row: the pinned apps first,
// the recently opened ones in the places they leave, and what is kept of
// both lists when apps go or change their key.
class TopRowPinsTest {

    private val all = ('a'..'p').map { it.toString() }

    // Apps are their own keys here.
    private fun TopRowPins.rowOf(
        recent: List<String>,
        columns: Int = 4,
        rows: Int = 1,
        visible: List<String> = all,
        rest: List<String> = visible
    ): List<String> = row(TopRowPins.Apps(visible, recent) { rest }, columns, rows) { it }

    @Test
    fun `with nothing pinned the row is the recent apps`() {
        assertEquals(listOf("d", "c", "b", "a"), TopRowPins().rowOf(listOf("d", "c", "b", "a", "e")))
    }

    @Test
    fun `pinned apps come first in the order they were pinned`() {
        val pins = TopRowPins().withPin("m").withPin("b")
        assertEquals(listOf("m", "b", "d", "c"), pins.rowOf(listOf("d", "c", "a")))
    }

    @Test
    fun `a pinned app is not shown a second time among the recent ones`() {
        val pins = TopRowPins(pins = listOf("c"))
        assertEquals(listOf("c", "d", "b", "a"), pins.rowOf(listOf("d", "c", "b", "a")))
    }

    @Test
    fun `pinning twice keeps one pin where it was`() {
        val pins = TopRowPins().withPin("a").withPin("b").withPin("a")
        assertEquals(listOf("a", "b"), pins.pins)
        assertEquals(listOf("b"), pins.withoutPin("a").pins)
    }

    @Test
    fun `more pins than places shows the first ones and keeps the rest`() {
        val pins = TopRowPins(pins = listOf("a", "b", "c", "d", "e", "f"))
        assertEquals(listOf("a", "b", "c", "d"), pins.rowOf(listOf("p")))
        // Shown again once the row has more places.
        assertEquals(listOf("a", "b", "c", "d", "e", "f", "p", "o"), pins.rowOf(listOf("p", "o", "n"), rows = 2))
    }

    @Test
    fun `an app told not to be suggested never fills the row`() {
        val pins = TopRowPins().withExcluded("d", true)
        assertEquals(listOf("c", "b", "a", "e"), pins.rowOf(listOf("d", "c", "b", "a", "e")))
        // Nor as one of the apps that complete the last row.
        assertEquals(listOf("c", "a", "b", "e"), pins.rowOf(listOf("c"), rest = listOf("d", "a", "b", "e")))
        assertEquals(listOf("d", "c", "b", "a"), pins.withExcluded("d", false).rowOf(listOf("d", "c", "b", "a")))
    }

    @Test
    fun `an app told not to be suggested still shows when it is pinned`() {
        val pins = TopRowPins(pins = listOf("d"), excluded = setOf("d"))
        assertEquals(listOf("d", "c", "b", "a"), pins.rowOf(listOf("d", "c", "b", "a")))
    }

    @Test
    fun `a last row the recent apps leave short is completed from the rest`() {
        val row = TopRowPins(pins = listOf("m")).rowOf(listOf("d", "c"), rest = listOf("c", "m", "x", "y", "z"))
        assertEquals(listOf("m", "d", "c", "x"), row)
    }

    @Test
    fun `only the last row is completed and no further row is started`() {
        val row = TopRowPins().rowOf(listOf("e", "d", "c", "b", "a"), rows = 3)
        assertEquals(listOf("e", "d", "c", "b", "a", "f", "g", "h"), row)
    }

    @Test
    fun `too few apps to complete a row shows what there is`() {
        val few = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), TopRowPins().rowOf(listOf("b"), visible = few))
    }

    @Test
    fun `nothing pinned and nothing opened yet leaves no row`() {
        assertTrue(TopRowPins().rowOf(emptyList()).isEmpty())
    }

    @Test
    fun `with fill off the row is the pinned apps alone`() {
        val pins = TopRowPins(pins = listOf("b", "a"), fill = false)
        assertEquals(listOf("b", "a"), pins.rowOf(listOf("d", "c")))
        assertTrue(TopRowPins(fill = false).rowOf(listOf("d", "c")).isEmpty())
    }

    @Test
    fun `a pinned app the drawer does not list is not shown and stays pinned`() {
        val pins = TopRowPins(pins = listOf("hidden", "b"))
        assertEquals(listOf("b", "d", "c", "a"), pins.rowOf(listOf("d", "c", "a")))
        assertTrue(pins.holds("hidden"))
    }

    @Test
    fun `an uninstalled app leaves the pins and the not suggested list`() {
        val pins = TopRowPins(
            pins = listOf("0/gone.app/Main", "0/kept.app/Main", "10/gone.app/Main"),
            excluded = setOf("0/gone.app/Other", "0/gone.application/Main")
        )
        val after = pins.withoutPackages(listOf("gone.app" to 0L))
        // The work profile's copy and an app whose name only starts the same stay.
        assertEquals(listOf("0/kept.app/Main", "10/gone.app/Main"), after.pins)
        assertEquals(setOf("0/gone.application/Main"), after.excluded)
        assertEquals(setOf("kept.app" to 0L, "gone.app" to 10L, "gone.application" to 0L), after.packages())
    }

    @Test
    fun `a key that names no app is no package`() {
        assertTrue(TopRowPins(pins = listOf("nonsense", "x/y/z")).packages().isEmpty())
    }

    @Test
    fun `keys follow an app whose key changed`() {
        val pins = TopRowPins(pins = listOf("0/a/Old", "0/b/Main", "0/a/New"), excluded = setOf("0/a/Old"))
        val moved = pins.withKeysMoved { if (it == "0/a/Old") "0/a/New" else it }
        assertEquals(listOf("0/a/New", "0/b/Main"), moved.pins)
        assertEquals(setOf("0/a/New"), moved.excluded)
    }

    @Test
    fun `pins and the not suggested list are stored and read back with the drawer's settings`() {
        val topRow = TopRowPins(pins = listOf("0/a/Main", "10/b/Main"), excluded = setOf("0/c/Main"), fill = false)
        val stored = DrawerExtras(topRow = topRow).encode()
        assertEquals(topRow, DrawerExtras.decode(stored).topRow)
        // A store from before the row had pins: none, and the row fills as it did.
        val before = DrawerExtras.decode("""{"locked":true}""").topRow
        assertEquals(TopRowPins(), before)
        assertTrue(before.fill)
        assertFalse(before.holds("0/a/Main"))
    }

    @Test
    fun `the drawer's key moves reach the top row`() {
        val extras = DrawerExtras(topRow = TopRowPins(pins = listOf("0/a/Old"), excluded = setOf("0/b/Old")))
        val moved = extras.withKeysMoved(app = { it.replace("Old", "New") })
        assertEquals(TopRowPins(pins = listOf("0/a/New"), excluded = setOf("0/b/New")), moved.topRow)
    }
}
