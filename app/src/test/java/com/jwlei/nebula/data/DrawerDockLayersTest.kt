package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Entries of the drawer dock over each other, by Dropping on a taken spot's
// three choices.
class DrawerDockLayersTest {
    private fun app(name: String) = DrawerDock.appKey(0, "com.$name", "com.$name.Main")
    private val a = app("a")
    private val b = app("b")
    private val c = app("c")
    private val d = app("d")
    private val folder = DrawerDock.folderKey("g1")
    private val panel = DrawerDock.widgetKey(7)
    private val clock = DrawerDock.widgetKey(8)

    private val none = DrawerDockRules(DockSpans.Overlap.NONE, setOf(panel))
    private val widgets = DrawerDockRules(DockSpans.Overlap.WIDGETS, setOf(panel))
    private val anything = DrawerDockRules(DockSpans.Overlap.ANYTHING, setOf(panel))

    // Two wide each, side by side: [clock clock panel panel].
    private val apart = DrawerDock().withWidget(null, clock, 2, 4).withWidget(null, panel, 2, 4)

    // The clock over the panel: [both both . .].
    private val stacked = apart.withPlaced(null, clock, 2, 4, widgets).withPlaced(null, panel, 0, 4, widgets)
        .withPlaced(null, clock, 0, 4, widgets)

    private fun DrawerDock.at(tab: String? = null) = spots(tab).map { it.key to it.column }

    private fun stored(dock: DrawerDock) = DrawerExtras.decode(DrawerExtras(dock = dock).encode()).dock

    // What builds before this one stored: read as it was, and written back
    // without a place for anything.
    @Test
    fun `an older dock reads and lies as it did`() {
        val json = """{"dock":{"enabled":true,"perTab":true,"entries":{"":["$a","gap:1","$panel","$b"],""" +
            """"t":["$c"]},"spans":{"$panel":2}}}"""
        val dock = DrawerExtras.decode(json).dock
        assertTrue(dock.places.isEmpty())
        val shared = dock.copy(perTab = false)
        assertEquals(listOf(a, null, panel, panel, b), shared.cells(null, 5))
        assertEquals(listOf(a to 0, panel to 2, b to 4), shared.at())
        assertEquals(json, DrawerExtras(dock = dock).encode())
        assertEquals(listOf(b), shared.waiting(null, 4))
    }

    @Test
    fun `stored and read back with its places, and none once nothing overlaps`() {
        assertEquals(listOf(panel to 0, clock to 0), stacked.at())
        assertEquals(stacked, stored(stacked))
        val moved = stacked.withPlaced(null, clock, 2, 4, widgets)
        assertTrue(moved.places.isEmpty())
        assertEquals(listOf(panel, clock), moved.entriesFor(null))
    }

    @Test
    fun `not allowed, a drop trades places or moves the others along`() {
        val dock = DrawerDock().withAdded(null, a).withAdded(null, b).withWidget(null, clock, 2, 5)
        val plain = DrawerDockRules()
        assertEquals(dock.withPlaced(null, a, 1, 5), dock.withPlaced(null, a, 1, 5, none))
        assertEquals(listOf(clock, clock, a, b), dock.withPlaced(null, clock, 0, 4, plain).cells(null, 4))
        assertNull(DrawerDock().withWidget(null, clock, 2, 2).adding(null, a, 2, plain))
        assertNull(DrawerDock().withWidget(null, clock, 2, 2).dropped(null, a, 2, plain, at = 0))
    }

    @Test
    fun `a Background panel lies over and under anything, whatever the choice`() {
        val dock = DrawerDock().withAdded(null, a).withWidget(null, panel, 2, 4)
        val over = dock.withPlaced(null, panel, 0, 4, none)
        assertEquals(listOf(a to 0, panel to 0), over.at())
        val under = dock.withPlaced(null, a, 2, 4, none)
        assertEquals(listOf(panel to 1, a to 2), under.at())
        // An app from the list, on the panel it is held over.
        assertEquals(2, dock.landingColumn(null, b, 4, none, at = 2))
        assertEquals(3, dock.landingColumn(null, b, 4, none, at = 3))
    }

    @Test
    fun `over widgets only, a widget is lain over and an app is not`() {
        val dock = DrawerDock().withWidget(null, clock, 2, 4).withAdded(null, a).withAdded(null, b)
        assertEquals(listOf(clock to 0, b to 3, a to 1), dock.withPlaced(null, a, 1, 4, widgets).at())
        // On an app they trade places.
        assertEquals(listOf(clock, clock, b, a), dock.withPlaced(null, a, 3, 4, widgets).cells(null, 4))
        // A widget over apps moves them along, as far as there is room.
        val wide = dock.withPlaced(null, clock, 1, 4, widgets)
        assertEquals(dock, wide)
        val roomy = dock.withRemoved(null, b).withPlaced(null, clock, 1, 4, widgets)
        assertEquals(listOf(null, clock, clock, a), roomy.cells(null, 4))
        // From the list: on the widget it is held over, else none is free.
        assertEquals(1, dock.landingColumn(null, c, 4, widgets, at = 1))
        assertNull(dock.landingColumn(null, c, 4, widgets, at = 2))
        assertNull(dock.landingColumn(null, c, 4, widgets))
    }

    @Test
    fun `an app that has to move goes onto a widget beside it, which stays`() {
        val dock = DrawerDock().withAdded(null, a).withWidget(null, clock, 2, 5)
            .withWidget(null, DrawerDock.widgetKey(9), 2, 5)
        val placed = dock.withPlaced(null, DrawerDock.widgetKey(9), 0, 5, widgets)
        assertEquals(listOf(clock to 1, a to 2, DrawerDock.widgetKey(9) to 0), placed.at())
    }

    @Test
    fun `over anything, it lands where it is dropped and nothing moves`() {
        val dock = DrawerDock().withAdded(null, a).withAdded(null, b).withAdded(null, c)
        assertEquals(listOf(b to 1, c to 2, a to 1), dock.withPlaced(null, a, 1, 4, anything).at())
        assertEquals(listOf(a to 0, b to 1, c to 2, d to 1), dock.dropped(null, d, 4, anything, at = 1)?.at())
        assertEquals(3, dock.landingColumn(null, d, 4, anything, at = 3))
        // Picked from a menu it has no place: a full dock is still full.
        assertNull(dock.adding(null, d, 3, anything))
    }

    @Test
    fun `a widget picked for a full dock goes over what it may, a Background panel behind it all`() {
        val dock = DrawerDock().withAdded(null, a).withAdded(null, b)
        assertNull(dock.adding(null, clock, 2, widgets, span = 2))
        assertEquals(listOf(a to 0, b to 1, clock to 0), dock.adding(null, clock, 2, anything, span = 2)?.at())
        assertEquals(listOf(panel to 0, a to 0, b to 1), dock.adding(null, panel, 2, none, span = 2)?.at())
        assertNull(dock.adding(null, panel, 1, none, span = 2))
        // An app picked for one whose cells are a panel's goes on that.
        val full = DrawerDock().withWidget(null, panel, 2, 2)
        assertEquals(listOf(panel to 0, a to 0), full.adding(null, a, 2, none)?.at())
    }

    @Test
    fun `brought to the front and sent to the back`() {
        assertEquals(WorkspaceGeometry.Stacking(below = false, above = true), stacked.stacking(null, panel))
        assertEquals(WorkspaceGeometry.Stacking(below = true, above = false), stacked.stacking(null, clock))
        val front = stacked.restacked(null, panel, toFront = true)
        assertEquals(listOf(clock, panel), front.spots(null).map { it.key })
        assertEquals(listOf(panel, panel, null, null), front.cells(null, 4))
        assertEquals(stacked, front.restacked(null, panel, toFront = false))
        assertEquals(WorkspaceGeometry.Stacking(below = false, above = false), apart.stacking(null, clock))
        assertEquals(apart, apart.restacked(null, clock, toFront = true))
    }

    // Set to Moves it aside later, what lies over each other stays so.
    @Test
    fun `with the choice changed, a drop moves only what is in its way`() {
        val dock = stacked.withAdded(null, a).withAdded(null, b)
        val traded = dock.withPlaced(null, a, 3, 4, none)
        assertEquals(listOf(panel to 0, clock to 0, b to 2, a to 3), traded.at())
        val far = stacked.withAdded(null, a).adding(null, c, 4, none)
        assertEquals(listOf(panel to 0, clock to 0, a to 2, c to 3), far?.at())
        assertNull(far?.adding(null, DrawerDock.widgetKey(9), 4, DrawerDockRules(), span = 1))
    }

    @Test
    fun `one taken off leaves the rest in their columns`() {
        val dock = stacked.withAdded(null, a)
        val gone = dock.withRemoved(null, clock)
        assertEquals(listOf(panel, panel, a), gone.cells(null, 3))
        assertTrue(gone.places.isEmpty())
        assertEquals(mapOf(panel to 2), gone.spans)
        val held = DrawerDock().withWidget(null, panel, 2, 4).withPlaced(null, a, 1, 4, none).withPlaced(null, b, 3, 4)
        assertEquals(listOf(panel to 0, b to 3), held.withoutPackage(0, "com.a").at())
        assertEquals(listOf(panel, panel, null, b), held.withoutPackage(0, "com.a").cells(null, 4))
        assertEquals(listOf(a to 1, b to 3), held.without(setOf(panel)).at())
    }

    @Test
    fun `a folder deleted and brought back is where it was, over what it was`() {
        val dock = DrawerDock().withWidget(null, panel, 2, 4).withPlaced(null, folder, 1, 4, none)
            .withPlaced(null, a, 1, 4, anything)
        val gone = dock.withoutFolders(setOf("g1"))
        assertEquals(listOf(panel to 0, a to 1), gone.at())
        assertEquals(dock, gone.withFolderBack(dock, "g1"))
        // Something else in its cell since: the first empty one.
        val two = DrawerDock().withWidget(null, panel, 2, 4).withPlaced(null, folder, 1, 4, none)
        val taken = two.withoutFolders(setOf("g1")).withPlaced(null, b, 1, 4, none)
        assertEquals(2, taken.withFolderBack(two, "g1").spots(null).first { it.key == folder }.column)
    }

    @Test
    fun `an app's new key keeps its column, and two that became one are one`() {
        val dock = DrawerDock().withWidget(null, panel, 2, 4).withPlaced(null, a, 1, 4, none).withPlaced(null, b, 3, 4)
        val held = { key: String -> DrawerDock.appOf(key).orEmpty() }
        val moved = DrawerExtras(dock).withKeysMoved({ if (it == held(a)) held(c) else it }).dock
        assertEquals(listOf(panel to 0, c to 1, b to 3), moved.at())
        val one = DrawerExtras(dock).withKeysMoved({ if (it == held(b)) held(a) else it }).dock
        assertEquals(listOf(panel to 0, a to 1), one.at())
        assertEquals(setOf(panel, a), one.places.getValue(DrawerDock.SHARED).keys)
    }

    @Test
    fun `restored widgets take their column and width to their new ids`() {
        val dock = stacked.copy(providers = mapOf(panel to "p/P", clock to "p/C"))
        // The panel's new id is the clock's old one.
        val moved = DockWidgetRestore.applied(dock) { id, _ -> id + 1 }
        assertEquals(listOf(clock to 0, DrawerDock.widgetKey(9) to 0), moved.at())
        assertEquals(setOf(8, 9), moved.widgetIds())
        assertEquals(mapOf(clock to 2, DrawerDock.widgetKey(9) to 2), moved.spans)
        // One that is no widget here leaves the other in its place.
        val one = DockWidgetRestore.checked(dock, setOf(7, 8)) { _, provider -> provider == "p/C" }
        assertEquals(listOf(clock to 0), one.at())
        assertTrue(one.places.isEmpty())
        assertEquals(dock.copy(providers = emptyMap()), DockWidgetRestore.checked(dock, setOf(7, 8)) { _, _ -> true })
    }

    @Test
    fun `a dock for each tab starts with the shared one's places`() {
        val dock = DrawerDock().withWidget(null, panel, 2, 4).withPlaced(null, a, 1, 4, none)
            .withPlaced(null, b, 1, 4, anything)
        val on = dock.withPerTab(true, listOf(null, "t"))
        assertEquals(listOf(panel to 0, a to 1, b to 1), on.at())
        // The widget is one view, the first tab's.
        assertEquals(listOf(a to 1, b to 1), on.at("t"))
        assertEquals(dock.at(), on.withPerTab(false, listOf(null, "t")).at())
        val own = DrawerDock(perTab = true).withWidget("t", panel, 2, 4).withPlaced("t", a, 1, 4, none)
        assertEquals(own.at("t"), own.withPerTab(false, listOf(null, "t")).at())
    }

    @Test
    fun `a narrower drawer shows what fits and lists the rest`() {
        val dock = DrawerDock().withWidget(null, panel, 2, 5).withPlaced(null, a, 1, 5, none)
            .withWidget(null, clock, 2, 5).withPlaced(null, b, 3, 5, widgets).withPlaced(null, c, 4, 5)
        assertEquals(listOf(panel, a, clock, b, c), dock.cells(null, 5))
        // Three columns: the clock is past them, and what lies on it too.
        assertEquals(listOf(panel, a, null), dock.cells(null, 3))
        assertEquals(setOf(clock, b, c), dock.waiting(null, 3).toSet())
        // A drag there leaves them where they are.
        val dragged = dock.withPlaced(null, a, 0, 3, widgets)
        assertEquals(listOf(a, panel, clock, b, c), dragged.cells(null, 5))
    }

    @Test
    fun `as rows it reads left to right, and a row moved takes that row's column`() {
        val dock = stacked.withPlaced(null, a, 3, 4)
        assertEquals(listOf(panel, clock, DrawerDock.gapKey(2), a), dock.listed(null))
        assertEquals(2, dock.withMoved(null, a, 2, none).spots(null).last { it.key == a }.column)
        // Past one that starts in its own column: over or under it.
        assertEquals(listOf(clock, panel), dock.withMoved(null, panel, 1, none).listed(null).take(2))
        assertEquals(listOf(a to 0), dock.withMoved(null, a, 0, widgets).at().filter { it.first == a })
        assertFalse(dock.withMoved(null, a, 0, DrawerDockRules()).at().isEmpty())
        assertEquals(apart.entriesFor(null), apart.listed(null))
    }

    @Test
    fun `an app added with no columns known takes the first empty cell`() {
        assertEquals(listOf(panel to 0, clock to 0, a to 2), stacked.withAdded(null, a).at())
        assertEquals(3, stacked.withAdded(null, a).used(null))
        assertEquals(setOf(7, 8), stacked.widgetIds())
        assertEquals(setOf("com.a" to 0L), stacked.withAdded(null, a).packages())
    }
}
