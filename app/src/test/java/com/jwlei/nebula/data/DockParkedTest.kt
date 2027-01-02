package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Test

// Expandable dock off and on again: what stood in the upper rows is back on
// its own cell. The dock is four columns, one row always showing, three when
// expanded, so ranks 0 to 3 are the bottom row and 4 to 11 the upper two.
class DockParkedTest {

    private val folding = LauncherPrefs(
        dock = DockPrefs(dockCount = 4, dockRows = 1, dockExpandedRows = 3, dockExpandable = true)
    )
    private val off = folding.withDock { copy(dockExpandable = false) }

    private fun app(rank: Int) =
        LauncherItem(id = "r$rank", itemType = ItemType.APP, container = ContainerType.DOCK, rank = rank)

    private fun widget(rank: Int, spanX: Int, spanY: Int) =
        app(rank).copy(id = "w", itemType = ItemType.WIDGET, spanX = spanX, spanY = spanY)

    private fun turnedOff(model: LauncherModel, prefs: LauncherPrefs = folding): LauncherModel {
        val grid = DockSpans.Grid.of(prefs)
        return regrid(DockParked.park(model, grid), grid.columns, grid.rows, grid.fold, grid.pages)
    }

    private fun regridded(model: LauncherModel, from: Int, to: Int, count: Int = 4, pages: Int = 1) =
        regrid(model, count, from, to, pages)

    private fun ranks(model: LauncherModel) = model.items.associate { it.id to it.rank }

    private fun parked(model: LauncherModel): Int = model.items.count { DockParked.isParked(it.rank) }

    @Test
    fun `icons and widgets of the upper rows are back on their cells, and sizes are kept`() {
        val dock = LauncherModel(items = listOf(app(0), app(7), widget(4, spanX = 2, spanY = 2)))
        val hidden = turnedOff(dock)
        assertEquals("the bottom row's stays, free slots or not", 0, ranks(hidden)["r0"])
        val drawn = DockSpans.shown(hidden.items, DockSpans.Grid.of(off)).map { it.item.id }
        assertEquals("only it is drawn", listOf("r0"), drawn)
        assertEquals(dock, regridded(hidden, from = 1, to = 3))
    }

    @Test
    fun `they stay in the model and do not count as items that don't fit`() {
        val hidden = turnedOff(LauncherModel(items = listOf(app(0), app(5), app(11))))
        assertEquals(2, parked(hidden))
        assertEquals(0, DockRows.leftOut(hidden, off))
    }

    @Test
    fun `an upper row of the second page is kept too`() {
        val prefs = folding.withDock { copy(dockPages = 2) }
        val dock = LauncherModel(items = listOf(app(1), app(12), app(18)))
        val hidden = turnedOff(dock, prefs)
        assertEquals("the second page's bottom row", 4, ranks(hidden)["r12"])
        assertEquals(dock, regridded(hidden, from = 1, to = 3, pages = 2))
    }

    @Test
    fun `more rows always showing bring back the rows they reach, the rest stay parked`() {
        val hidden = turnedOff(LauncherModel(items = listOf(app(5), app(10))))
        val two = regridded(hidden, from = 1, to = 2)
        assertEquals("the second row", 5, ranks(two)["r5"])
        assertEquals("the third waits", 1, parked(two))
        assertEquals(mapOf("r5" to 5, "r10" to 10), ranks(regridded(two, from = 2, to = 3)))
    }

    @Test
    fun `other columns meanwhile keep the row and column, and one whose column is gone takes a free slot`() {
        val hidden = turnedOff(LauncherModel(items = listOf(app(5), app(7))))
        val back = regridded(hidden, from = 1, to = 3, count = 3)
        assertEquals("second row, second column", 4, ranks(back)["r5"])
        assertEquals("its fourth column is gone", 0, ranks(back)["r7"])
    }

    @Test
    fun `an item that takes a free slot is not put under a widget that came back`() {
        val upper = LauncherModel(items = listOf(widget(4, spanX = 3, spanY = 2), app(7)))
        val bottom = LauncherModel(items = listOf(app(0), app(1), app(2)))
        val hidden = turnedOff(upper).let { it.copy(items = it.items + bottom.items) }
        assertEquals("the one waiting has no slot free of it", 9, ranks(regridded(hidden, 1, 3, count = 3))["r7"])
    }
}
