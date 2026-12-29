package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Test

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
        val moved = DockRows.regrid(dock(2, 9), count = 5, from = 1, to = 2, pages = 2)
        assertEquals(mapOf("r2" to 2, "r9" to 14), ranks(moved))
    }

    @Test
    fun `a row taken away moves its icons to free slots`() {
        // Two rows of 3 on one page: slot 4 is the upper row's middle.
        val moved = DockRows.regrid(dock(0, 4), count = 3, from = 2, to = 1, pages = 1)
        assertEquals(mapOf("r0" to 0, "r4" to 1), ranks(moved))
    }

    // The upper row's five waited at ranks 5 to 9; read as page 1 they went
    // to 10 and on, and stayed hidden with their row back.
    @Test
    fun `a row taken away and put back brings its icons back`() {
        val full = dock(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)
        val one = DockRows.regrid(full, count = 5, from = 2, to = 1, pages = 1)
        assertEquals(
            5, DockRows.leftOut(one, LauncherPrefs(dock = DockPrefs(dockCount = 5, dockRows = 1, dockPages = 1)))
        )
        val two = DockRows.regrid(one, count = 5, from = 1, to = 2, pages = 1)
        assertEquals(ranks(full), ranks(two))
        assertEquals(
            0, DockRows.leftOut(two, LauncherPrefs(dock = DockPrefs(dockCount = 5, dockRows = 2, dockPages = 1)))
        )
    }

    // One on a page the dock no longer has is no icon of that page.
    @Test
    fun `an icon waiting past the last page takes a free slot when a row is added`() {
        val moved = DockRows.regrid(dock(0, 7), count = 5, from = 1, to = 2, pages = 1)
        assertEquals(mapOf("r0" to 0, "r7" to 1), ranks(moved))
    }

    @Test
    fun `with no free slot left an icon waits past the last one`() {
        val moved = DockRows.regrid(dock(0, 1, 2, 3), count = 2, from = 2, to = 1, pages = 1)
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
        val moved = DockRows.reshapeEvery(model, { columns.getValue(it) }, rows = 1 to 2, fold = 2, pages = 2)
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
        val moved = DockRows.regrid(model, count = 5, from = 1, to = 3, pages = 1)
        assertEquals(7, moved.items.first { it.id == "home" }.rank)
    }

    private fun rows(always: Int, expanded: Int) =
        LauncherPrefs(dock = DockPrefs(dockCount = 4, dockRows = always, dockExpandedRows = expanded))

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

    private fun widget(rank: Int, tall: Int) = LauncherItem(
        id = "w", itemType = ItemType.WIDGET, container = ContainerType.DOCK, rank = rank, spanY = tall
    )

    // Three rows, none folded, then the bottom two always showing of the
    // same three: the grid is as it was, the widget is cut at the fold.
    @Test
    fun `a new fold makes a widget across it shorter on every screen`() {
        val waiting = HomeLayout(items = listOf(widget(rank = 5, tall = 2)))
        val model = LauncherModel(items = listOf(widget(rank = 0, tall = 3)), layouts = mapOf("LIST" to waiting))
        val folded = DockRows.reshapeEvery(model, { 5 }, rows = 3 to 3, fold = 2, pages = 1)
        assertEquals(0 to 2, folded.items.single().let { it.rank to it.spanY })
        assertEquals(5 to 1, folded.layouts.getValue("LIST").items.single().let { it.rank to it.spanY })
    }

    // Five rows down to three: the widget keeps its row, and has two fewer
    // above it.
    @Test
    fun `fewer rows make a widget that stood out of them shorter`() {
        val model = LauncherModel(items = listOf(widget(rank = 10, tall = 3)))
        val lower = DockRows.reshapeEvery(model, { 5 }, rows = 5 to 3, fold = 3, pages = 1)
        assertEquals(10 to 1, lower.items.single().let { it.rank to it.spanY })
    }
}
