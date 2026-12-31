package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Test

// A dock of `count` columns regridded from and to so many rows, all showing.
internal fun regrid(model: LauncherModel, count: Int, from: Int, to: Int, pages: Int): LauncherModel =
    DockRows.regrid(model, from, DockSpans.Grid(count, to, pages))

class DockRowsTest {

    private fun dock(vararg ranks: Int) = LauncherModel(
        items = ranks.map {
            LauncherItem(id = "r$it", itemType = ItemType.APP, container = ContainerType.DOCK, rank = it)
        }
    )

    private fun ranks(model: LauncherModel) = model.items.associate { it.id to it.rank }

    @Test
    fun `one row means what a rank always meant, more multiply a page's slots`() {
        val one = LauncherPrefs(dock = DockPrefs(dockCount = 5, dockPages = 2))
        assertEquals("one row, a page", 5, DockRows.perPage(one))
        assertEquals("one row, two pages", 10, DockRows.slots(one))
        val three = one.withDock { copy(dockRows = 3) }
        assertEquals("three rows, a page", 15, DockRows.perPage(three))
        assertEquals("three rows, two pages", 30, DockRows.slots(three))
    }

    @Test
    fun `items past the last slot are counted as left out`() {
        val home = LauncherItem(id = "home", itemType = ItemType.APP, rank = 40)
        val model = dock(0, 4, 5, 9).let { it.copy(items = it.items + home) }
        assertEquals(0, DockRows.leftOut(model, LauncherPrefs(dock = DockPrefs(dockCount = 5, dockPages = 2))))
        // One page of five: ranks 5 and 9 wait for the second.
        assertEquals(2, DockRows.leftOut(model, LauncherPrefs(dock = DockPrefs(dockCount = 5, dockPages = 1))))
        // A second row makes room for them on the one page.
        assertEquals(
            0, DockRows.leftOut(model, LauncherPrefs(dock = DockPrefs(dockCount = 5, dockRows = 2, dockPages = 1)))
        )
    }

    // Roomy asks for four columns, whatever the dock holds.
    @Test
    fun `on one page more columns are given, and fewer down to the last one with an icon`() {
        fun columns(dock: LauncherModel, now: Int, asked: Int) =
            DockRows.columnsKeeping(dock, LauncherPrefs(dock = DockPrefs(dockCount = now, dockPages = 1)), asked)
        assertEquals("five icons in five", 5, columns(dock(0, 1, 2, 3, 4), now = 5, asked = 4))
        assertEquals("an icon in the sixth of seven", 6, columns(dock(0, 5), now = 7, asked = 4))
        assertEquals("three icons in seven", 4, columns(dock(0, 1, 2), now = 7, asked = 4))
        assertEquals("none in seven", 4, columns(dock(), now = 7, asked = 4))
        assertEquals("one more than four", 5, columns(dock(0, 3), now = 4, asked = 5))
    }

    // A rank past the first page, or the first row, is another place with
    // other columns: those docks keep theirs.
    @Test
    fun `a dock with icons on its second page or row keeps its columns`() {
        val pages = LauncherPrefs(dock = DockPrefs(dockCount = 5, dockPages = 2))
        assertEquals(5, DockRows.columnsKeeping(dock(0, 5), pages, asked = 4))
        assertEquals(5, DockRows.columnsKeeping(dock(0, 5), pages, asked = 6))
        assertEquals(4, DockRows.columnsKeeping(dock(0, 3), pages, asked = 4))
        val rows = LauncherPrefs(dock = DockPrefs(dockCount = 5, dockRows = 2, dockPages = 1))
        assertEquals(5, DockRows.columnsKeeping(dock(0, 6), rows, asked = 4))
    }

    @Test
    fun `a row added keeps every icon on its page and column`() {
        // Page 0 slot 2, page 1 slot 4, with five columns.
        val moved = regrid(dock(2, 9), count = 5, from = 1, to = 2, pages = 2)
        assertEquals(mapOf("r2" to 2, "r9" to 14), ranks(moved))
    }

    @Test
    fun `a row taken away moves its icons to free slots`() {
        // Two rows of 3 on one page: slot 4 is the upper row's middle.
        val moved = regrid(dock(0, 4), count = 3, from = 2, to = 1, pages = 1)
        assertEquals(mapOf("r0" to 0, "r4" to 1), ranks(moved))
    }

    private fun widget(rank: Int, spanX: Int, spanY: Int = 1) = LauncherItem(
        id = "w$rank", itemType = ItemType.WIDGET, container = ContainerType.DOCK, rank = rank,
        spanX = spanX, spanY = spanY
    )

    @Test
    fun `an icon whose row goes is not put under a widget that stays`() {
        val dock = dock(5).let { it.copy(items = it.items + widget(0, spanX = 3)) }
        val moved = regrid(dock, count = 4, from = 2, to = 1, pages = 1)
        assertEquals(mapOf("w0" to 0, "r5" to 3), ranks(moved))
    }

    @Test
    fun `a widget taller than its rows keeps only the cells it is drawn on`() {
        // Three rows of 4 to two, the upper one hidden while folded: the
        // widget is one row tall below the fold, the row above it free.
        val dock = dock(3, 8).let { it.copy(items = it.items + widget(0, spanX = 3, spanY = 3)) }
        val folding = DockSpans.Grid(columns = 4, rows = 2, pages = 1, fold = 1)
        assertEquals(mapOf("w0" to 0, "r3" to 3, "r8" to 4), ranks(DockRows.regridEvery(dock, { 4 }, 3, folding)))
        // All of it always showing, the widget has both rows.
        val plain = folding.copy(fold = 2)
        assertEquals(mapOf("w0" to 0, "r3" to 3, "r8" to 7), ranks(DockRows.regridEvery(dock, { 4 }, 3, plain)))
    }

    // The upper row's five waited at ranks 5 to 9; read as page 1 they went
    // to 10 and on, and stayed hidden with their row back.
    @Test
    fun `a row taken away and put back brings its icons back`() {
        val full = dock(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)
        val one = regrid(full, count = 5, from = 2, to = 1, pages = 1)
        assertEquals(
            5, DockRows.leftOut(one, LauncherPrefs(dock = DockPrefs(dockCount = 5, dockRows = 1, dockPages = 1)))
        )
        val two = regrid(one, count = 5, from = 1, to = 2, pages = 1)
        assertEquals(ranks(full), ranks(two))
        assertEquals(
            0, DockRows.leftOut(two, LauncherPrefs(dock = DockPrefs(dockCount = 5, dockRows = 2, dockPages = 1)))
        )
    }

    // One on a page the dock no longer has is no icon of that page.
    @Test
    fun `an icon waiting past the last page takes a free slot when a row is added`() {
        val moved = regrid(dock(0, 7), count = 5, from = 1, to = 2, pages = 1)
        assertEquals(mapOf("r0" to 0, "r7" to 1), ranks(moved))
    }

    @Test
    fun `with no free slot left an icon waits past the last one`() {
        val moved = regrid(dock(0, 1, 2, 3), count = 2, from = 2, to = 1, pages = 1)
        val ranks = ranks(moved)
        assertEquals(0, ranks["r0"])
        assertEquals(1, ranks["r1"])
        assertEquals(setOf(2, 3), setOf(ranks["r2"], ranks["r3"]))
    }

    @Test
    fun `every screen and style is regridded with its own columns`() {
        // Shown: the wide screen, 7 columns, rank 6 its first page's last slot.
        // Waiting: the main screen, 5 columns, rank 6 page 1 slot 1.
        val shown = dock(6)
        val waiting = HomeLayout(items = dock(6).items)
        val model = shown.copy(
            screen = "WIDE",
            layouts = mapOf("LIST" to waiting),
            screens = mapOf("" to ScreenLayout(home = waiting, layouts = mapOf("LIST" to waiting)))
        )
        val columns = mapOf("WIDE" to 7, "" to 5)
        val two = DockSpans.Grid(columns = 5, rows = 2, pages = 2)
        val moved = DockRows.regridEvery(model, { columns.getValue(it) }, from = 1, two)
        assertEquals(mapOf("r6" to 6), ranks(moved))
        assertEquals(6, moved.layouts.getValue("LIST").items.single().rank)
        val main = moved.screens.getValue("")
        assertEquals(11, main.home.items.single().rank)
        assertEquals(11, main.layouts.getValue("LIST").items.single().rank)
    }

    @Test
    fun `workspace items are left alone`() {
        val home = LauncherItem(id = "home", itemType = ItemType.APP, container = ContainerType.WORKSPACE, rank = 7)
        val model = dock(1).let { it.copy(items = it.items + home) }
        val moved = regrid(model, count = 5, from = 1, to = 3, pages = 1)
        assertEquals(7, moved.items.first { it.id == "home" }.rank)
    }

    private fun rows(always: Int, expanded: Int) =
        LauncherPrefs(
            dock = DockPrefs(dockCount = 4, dockRows = always, dockExpandable = true, dockExpandedRows = expanded)
        )

    @Test
    fun `the grid has the expanded dock's rows, the folded dock the rows always showing`() {
        val folding = rows(always = 2, expanded = 5)
        assertEquals(5, DockRows.rows(folding))
        assertEquals(2, DockRows.shown(folding))
        assertEquals(true, DockRows.expandable(folding))
        assertEquals("a page's slots are the whole dock's", 20, DockRows.perPage(folding))
        assertEquals("held to the most", DockRows.MAX, DockRows.rows(rows(always = 2, expanded = 9)))
    }

    @Test
    fun `an expanded size not above the rows always showing is a dock that doesn't fold`() {
        listOf(0, 2, 3).forEach { expanded ->
            val plain = rows(always = 3, expanded = expanded)
            assertEquals("$expanded", 3, DockRows.rows(plain))
            assertEquals("$expanded", 3, DockRows.shown(plain))
            assertEquals("$expanded", false, DockRows.expandable(plain))
        }
    }

    @Test
    fun `with Expandable dock off the dock is its rows, up to five`() {
        val off = rows(always = 2, expanded = 4).withDock { copy(dockExpandable = false) }
        assertEquals(2, DockRows.rows(off))
        assertEquals(false, DockRows.expandable(off))
        assertEquals(5, DockRows.rows(off.withDock { copy(dockRows = 5) }))
        assertEquals(false, DockExpandable.canExpand(off.withDock { copy(dockRows = 5) }))
        assertEquals(true, DockExpandable.canExpand(off))
    }

    private fun LauncherPrefs.storing(writes: List<PrefWrite<*>>) = LauncherPreferences.applied(this, writes)

    private fun LauncherPrefs.turned(on: Boolean) = storing(DockExpandable.expandableWrites(this, on))

    @Test
    fun `turned on the first time the dock expands to two rows more, five at most`() {
        val fresh = LauncherPrefs()
        mapOf(1 to 3, 2 to 4, 3 to 5, 4 to 5).forEach { (always, expanded) ->
            val on = fresh.withDock { copy(dockRows = always) }.turned(on = true)
            assertEquals("$always", true, DockRows.expandable(on))
            assertEquals("$always", expanded, DockRows.rows(on))
        }
    }

    @Test
    fun `turned off and on again the dock expands to what it did`() {
        val off = rows(always = 1, expanded = 5).turned(on = false)
        assertEquals(1, DockRows.rows(off))
        assertEquals("kept", 5, off.dock.dockExpandedRows)
        assertEquals(5, DockRows.rows(off.turned(on = true)))
        // Unless the rows always showing have reached it meanwhile.
        val low = rows(always = 1, expanded = 2).turned(on = false)
        assertEquals(5, DockRows.rows(low.storing(DockExpandable.rowsWrites(low, 3)).turned(on = true)))
    }

    @Test
    fun `Dock rows raised to the expanded size pushes it one row up`() {
        fun raised(to: Int, from: LauncherPrefs) =
            from.storing(DockExpandable.rowsWrites(from, to)).dock.dockExpandedRows
        val folding = rows(always = 1, expanded = 3)
        assertEquals("below it", 3, raised(2, folding))
        assertEquals("to it", 4, raised(3, folding))
        assertEquals("past it", 5, raised(4, folding))
        assertEquals("all five", 5, raised(5, folding))
        val off = folding.withDock { copy(dockExpandable = false) }
        assertEquals("with the switch off it waits", 3, raised(4, off))
    }

    @Test
    fun `the expanded size goes back to what the switch first sets, and is no change with it off`() {
        val fresh = LauncherPrefs()
        val folding = rows(always = 2, expanded = 5)
        assertEquals(4, DockExpandable.expandedDefault(folding, fresh).dock.dockExpandedRows)
        val off = folding.withDock { copy(dockExpandable = false) }
        assertEquals(5, DockExpandable.expandedDefault(off, fresh).dock.dockExpandedRows)
    }
}
