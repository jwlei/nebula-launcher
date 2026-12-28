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

    @Test
    fun `pinning an app takes it off the not suggested list`() {
        val pinned = TopRowPins(excluded = setOf("d", "e")).withPin("d")
        assertEquals(setOf("e"), pinned.excluded)
        // Unpinned again, it is one of the apps that fill the row.
        assertEquals(listOf("d", "c", "b", "a"), pinned.withoutPin("d").rowOf(listOf("d", "c", "b", "a")))
        assertEquals(setOf("e"), TopRowPins(excluded = setOf("d", "e")).withPinAt("d", 0, emptyList()).excluded)
    }

    @Test
    fun `a pinned app moves to another pin's place and the others make room`() {
        val pins = TopRowPins(pins = listOf("a", "b", "c"))
        val shown = pins.pins
        assertEquals(listOf("b", "c", "a"), pins.withPinAt("a", 2, shown).pins)
        assertEquals(listOf("c", "a", "b"), pins.withPinAt("c", 0, shown).pins)
        assertEquals(listOf("b", "a", "c"), pins.withPinAt("a", 1, shown).pins)
        assertEquals(shown, pins.withPinAt("b", 1, shown).pins)
    }

    @Test
    fun `an app dropped among the pins is pinned at that place`() {
        val pins = TopRowPins(pins = listOf("a", "b"))
        assertEquals(listOf("x", "a", "b"), pins.withPinAt("x", 0, pins.pins).pins)
        assertEquals(listOf("a", "x", "b"), pins.withPinAt("x", 1, pins.pins).pins)
        assertEquals(listOf("a", "b", "x"), pins.withPinAt("x", 2, pins.pins).pins)
        // A place out of range is the nearest end.
        assertEquals(listOf("a", "b", "x"), pins.withPinAt("x", 9, pins.pins).pins)
        assertEquals(listOf("x", "a", "b"), pins.withPinAt("x", -3, pins.pins).pins)
        assertEquals(listOf("x"), TopRowPins().withPinAt("x", 0, emptyList()).pins)
    }

    @Test
    fun `a pin that does not show keeps its place beside its neighbours`() {
        // "hidden" is a hidden app's, "over" one more than the row holds.
        val pins = TopRowPins(pins = listOf("a", "hidden", "b", "c", "over"))
        val shown = listOf("a", "b", "c")
        assertEquals(listOf("hidden", "b", "a", "c", "over"), pins.withPinAt("a", 1, shown).pins)
        assertEquals(listOf("a", "hidden", "b", "c", "x", "over"), pins.withPinAt("x", 3, shown).pins)
    }

    @Test
    fun `a drop past the last pin lands at the end of the pins`() {
        val pins = TopRowPins(pins = listOf("a", "b", "c"))
        // A pinned app takes a pin's place, the last at most.
        assertEquals(2, pins.landing("a", 7, shownPins = 3))
        assertEquals(1, pins.landing("a", 1, shownPins = 3))
        // Any other goes to a pin's place or right after the last.
        assertEquals(3, pins.landing("x", 7, shownPins = 3))
        assertEquals(0, pins.landing("x", 0, shownPins = 3))
        assertEquals(0, TopRowPins().landing("x", 5, shownPins = 0))
    }

    // Show on, Every tab.
    private val everyTab = TopRowPins(
        pins = listOf("0/a/Main", "0/b/Main"), excluded = setOf("0/x/Main"), perTab = true,
        tabs = mapOf("games" to listOf("0/c/Main", "0/a/Main"), "work" to listOf("10/a/Main"))
    )

    @Test
    fun `pins stored before every tab had a row are the All tab's`() {
        val stored = """{"topRow":{"pins":["0/a/Main"],"excluded":["0/b/Main"],"fill":false}}"""
        val before = DrawerExtras.decode(stored).topRow
        assertFalse(before.perTab)
        val after = before.copy(perTab = true)
        assertEquals(listOf("0/a/Main"), after.forTab(null).pins)
        assertTrue(after.forTab("games").pins.isEmpty())
        // Don't suggest and Fill with recent apps are every tab's.
        assertEquals(setOf("0/b/Main"), after.forTab("games").excluded)
        assertFalse(after.forTab("games").fill)
    }

    @Test
    fun `every tab's pins are stored and read back`() {
        val stored = DrawerExtras(topRow = everyTab).encode()
        assertEquals(everyTab, DrawerExtras.decode(stored).topRow)
    }

    @Test
    fun `an edit on one tab leaves the others' pins`() {
        val pinned = everyTab.edited("games") { withPin("0/x/Main") }
        assertEquals(listOf("0/c/Main", "0/a/Main", "0/x/Main"), pinned.forTab("games").pins)
        assertEquals(everyTab.pins, pinned.pins)
        assertEquals(everyTab.forTab("work").pins, pinned.forTab("work").pins)
        // Off the Don't suggest list, which is one for all of them.
        assertTrue(pinned.excluded.isEmpty())

        val all = everyTab.edited(null) { withoutPin("0/a/Main") }
        assertEquals(listOf("0/b/Main"), all.pins)
        assertEquals(everyTab.tabs, all.tabs)
        // The last pin of a tab leaves nothing of it.
        assertEquals(setOf("games"), everyTab.edited("work") { withoutPin("10/a/Main") }.tabs.keys)
    }

    @Test
    fun `with the row on the All tab alone every edit is of its pins`() {
        val one = everyTab.copy(perTab = false)
        assertEquals(one.pins, one.forTab("games").pins)
        val pinned = one.edited("games") { withPin("0/z/Main") }
        assertEquals(one.pins + "0/z/Main", pinned.pins)
        // The tabs' own are kept for when each has a row again.
        assertEquals(one.tabs, pinned.tabs)
    }

    @Test
    fun `a tab's row fills with its own apps and hides a pin it no longer lists`() {
        val pins = TopRowPins(perTab = true, tabs = mapOf("games" to listOf("moved", "g2")))
        val row = pins.forTab("games").rowOf(listOf("g3", "g1"), visible = listOf("g1", "g2", "g3"))
        assertEquals(listOf("g2", "g3", "g1"), row)
        // Kept, as a hidden app's is.
        assertTrue(pins.forTab("games").holds("moved"))
    }

    @Test
    fun `an uninstalled app leaves every tab's pins`() {
        val after = everyTab.withoutPackages(listOf("a" to 0L))
        assertEquals(listOf("0/b/Main"), after.pins)
        assertEquals(mapOf("games" to listOf("0/c/Main"), "work" to listOf("10/a/Main")), after.tabs)
        assertEquals(setOf("games"), everyTab.withoutPackages(listOf("a" to 10L)).tabs.keys)
        assertEquals(setOf("a" to 0L, "b" to 0L, "c" to 0L, "a" to 10L, "x" to 0L), everyTab.packages())
    }

    @Test
    fun `keys move in every tab's pins`() {
        val moved = everyTab.withKeysMoved { it.replace("/a/Main", "/a/New") }
        assertEquals(listOf("0/a/New", "0/b/Main"), moved.pins)
        assertEquals(mapOf("games" to listOf("0/c/Main", "0/a/New"), "work" to listOf("10/a/New")), moved.tabs)
    }

    @Test
    fun `a deleted tab takes its pins along, and Undo brings them back`() {
        val games = DrawerGroup("Games", emptySet(), id = "games")
        val other = DrawerGroup("Other", emptySet(), id = "other")
        val folder = DrawerGroup("Folder", emptySet(), type = DrawerGroupType.FOLDER, id = "folder")
        assertEquals(setOf("games"), TopRowPins.tabsGone(listOf(games, other, folder), listOf(other)))
        // One made a folder keeps them for when it is a tab again.
        val retyped = games.copy(type = DrawerGroupType.FOLDER)
        assertTrue(TopRowPins.tabsGone(listOf(games), listOf(retyped)).isEmpty())

        val gone = everyTab.withoutTabs(setOf("games"))
        assertEquals(setOf("work"), gone.tabs.keys)
        assertEquals(everyTab.tabs, gone.withTabBack(everyTab, "games").tabs)
        assertEquals(gone, gone.withTabBack(everyTab, "never pinned to"))
    }

    @Test
    fun `the row is at the top until it is moved, and stays where it is through an edit`() {
        val before = DrawerExtras.decode("""{"topRow":{"pins":["0/a/Main"]}}""").topRow
        assertEquals(TopRowPlace.TOP, before.place)
        val moved = before.copy(place = TopRowPlace.BOTTOM, perTab = true).edited("games") { withPin("0/b/Main") }
        assertEquals(TopRowPlace.BOTTOM, moved.place)
        assertEquals(TopRowPlace.BOTTOM, DrawerExtras.decode(DrawerExtras(topRow = moved).encode()).topRow.place)
        // One this version doesn't know is the default, not a lost setting.
        assertEquals(TopRowPlace.TOP, DrawerExtras.decode("""{"topRow":{"place":"SIDE"}}""").topRow.place)
    }

    @Test
    fun `at the bottom the first pins' row is the lowest`() {
        // Each row's top and height, the first pins' first.
        val atTop = listOf(100 to 50, 150 to 50, 200 to 50)
        val atBottom = atTop.reversed()
        assertEquals(0, TopRowPlace.lineAt(atTop, 110f, 0))
        assertEquals(2, TopRowPlace.lineAt(atBottom, 110f, 0))
        assertEquals(0, TopRowPlace.lineAt(atBottom, 249f, 0))
        assertEquals(1, TopRowPlace.lineAt(atBottom, 150f, 0))
        // A little off either end is still the row there; further is none.
        assertEquals(2, TopRowPlace.lineAt(atBottom, 90f, 16))
        assertEquals(0, TopRowPlace.lineAt(atBottom, 260f, 16))
        assertEquals(null, TopRowPlace.lineAt(atBottom, 80f, 16))
        assertEquals(null, TopRowPlace.lineAt(atBottom, 270f, 16))
        assertEquals(null, TopRowPlace.lineAt(emptyList(), 0f, 16))
    }

    @Test
    fun `an app dragged off the row comes back to its place`() {
        val before = listOf("a", "b", "c", "d")
        fun back(now: List<String>, key: String) = TopRowPins(pins = now).withPinBack(before, key).pins
        assertEquals(before, back(listOf("a", "c", "d"), "b"))
        assertEquals(before, back(listOf("b", "c", "d"), "a"))
        assertEquals(before, back(listOf("a", "b", "c"), "d"))
        // The row changed meanwhile: beside the pin it came after.
        assertEquals(listOf("d", "a", "c"), back(listOf("d", "a"), "c"))
        // Pinned again already, once is enough.
        assertEquals(before, back(before, "b"))
    }

    // What a list of all the apps shows beside that row.
    private fun TopRowPins.listBeside(row: List<String>, places: Int = 4, apps: List<String> = all) =
        TopRowPins.listed(apps, leftOut(row, places), folders = false) { it }

    @Test
    fun `pinned apps stay in the list unless told otherwise`() {
        val pins = TopRowPins(pins = listOf("b", "c"))
        assertEquals(all, pins.listBeside(pins.rowOf(emptyList())))
    }

    @Test
    fun `off, the row's pins leave the list and the recent apps beside them stay`() {
        val pins = TopRowPins(pins = listOf("b", "c"), keepInList = false)
        val row = pins.rowOf(listOf("d", "e"))
        assertEquals(listOf("b", "c", "d", "e"), row)
        assertEquals(all - setOf("b", "c"), pins.listBeside(row))
    }

    @Test
    fun `a pin the row doesn't show stays in the list`() {
        val pins = TopRowPins(pins = listOf("a", "b", "c", "d", "e", "f"), keepInList = false)
        assertEquals("more than its cells", all - setOf("a", "b", "c", "d"), pins.listBeside(pins.rowOf(emptyList())))
        val two = pins.rowOf(emptyList(), rows = 2)
        assertEquals("one of two rows fits", all - setOf("a", "b", "c", "d"), pins.listBeside(two, places = 4))
        assertEquals("no room for the row", all, pins.listBeside(two, places = 0))
        assertEquals("no row", all, pins.listBeside(emptyList()))
    }

    @Test
    fun `with a row on every tab each list leaves out its own tab's pins`() {
        val pins = TopRowPins(
            pins = listOf("a"), tabs = mapOf("work" to listOf("b")), perTab = true, keepInList = false
        )
        fun listOn(tab: String?) = pins.forTab(tab).run { listBeside(rowOf(emptyList())) }
        assertEquals(all - "a", listOn(null))
        assertEquals(all - "b", listOn("work"))
        assertEquals(all, listOn("other"))
    }

    @Test
    fun `a list of pinned apps alone keeps them, unless it has a folder`() {
        val apps = listOf("a", "b")
        val pins = TopRowPins(pins = apps, keepInList = false)
        assertEquals(apps, pins.listBeside(apps, apps = apps))
        assertEquals(emptyList<String>(), TopRowPins.listed(apps, apps.toSet(), folders = true) { it })
    }

    @Test
    fun `a drag in the list keeps the places of the apps left out`() {
        val before = listOf("a", "b", "c", "d")
        assertEquals(
            listOf("a", "b", "d", "c"), TopRowPins.orderWith(setOf("b"), order = listOf("a", "d", "c"), before)
        )
        assertEquals("the first ones", before, TopRowPins.orderWith(setOf("a", "b"), listOf("c", "d"), before))
        assertEquals(listOf("d", "a"), TopRowPins.orderWith(emptySet(), listOf("d", "a"), before))
    }
}
