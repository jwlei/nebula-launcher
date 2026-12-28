package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

// A widget in the home screen's dock: the cells it takes, what moves aside
// for it, and that no change of the dock's size loses it.
class DockSpansTest {

    // Five columns, one row, one page unless said.
    private val row = DockSpans.Grid(columns = 5, rows = 1, pages = 1)
    private val tall = DockSpans.Grid(columns = 4, rows = 2, pages = 2)

    private fun app(id: String, rank: Int) = LauncherItem(
        id = id, itemType = ItemType.APP, container = ContainerType.DOCK, rank = rank,
        packageName = "p.$id", className = "c.$id"
    )

    private fun widget(id: String, rank: Int, spanX: Int = 1, spanY: Int = 1) = LauncherItem(
        id = id, itemType = ItemType.WIDGET, container = ContainerType.DOCK, rank = rank,
        spanX = spanX, spanY = spanY, appWidgetId = 7, widgetProvider = "p.w/p.w.Provider"
    )

    private fun pageWidget(id: String, spanX: Int, spanY: Int) = LauncherItem(
        id = id, itemType = ItemType.WIDGET, container = ContainerType.WORKSPACE, page = 0, cellX = 1, cellY = 2,
        spanX = spanX, spanY = spanY, appWidgetId = 7, widgetProvider = "p.w/p.w.Provider"
    )

    private fun model(vararg items: LauncherItem) = LauncherModel(items = items.toList(), pageCount = 1)

    private fun LauncherModel.item(id: String) = items.first { it.id == id }

    private fun LauncherModel.block(id: String, grid: DockSpans.Grid) =
        DockSpans.shown(items, grid).first { it.item.id == id }

    @Test
    fun aWidgetFromAPageTakesItsWholeCellsAroundTheDrop() {
        val docked = DockSpans.docked(model(pageWidget("w", 3, 1)), "w", hit = 2, grid = row, page = 5 to 6)
        val widget = docked.item("w")
        assertEquals(ContainerType.DOCK, widget.container)
        assertEquals(1, widget.rank)
        assertEquals(3 to 1, widget.spanX to widget.spanY)
        assertEquals(7, widget.appWidgetId)
        assertEquals(listOf(1, 2, 3), DockSpans.cellsOf(docked, "w", row))
    }

    @Test
    fun aWidgetOnHalfCellsDocksOnWholeOnes() {
        val halves = pageWidget("w", 5, 3).copy(unitsX = 2, unitsY = 2, halfCells = true)
        val widget = DockSpans.docked(model(halves), "w", hit = 0, grid = row, page = 5 to 6).item("w")
        assertEquals(3 to 1, widget.spanX to widget.spanY)
        assertEquals(1 to 1, widget.unitsX to widget.unitsY)
    }

    @Test
    fun aWidgetTallerThanTheDockIsHeldToItsRows() {
        val widget = DockSpans.docked(model(pageWidget("w", 2, 4)), "w", hit = 5, grid = tall, page = 5 to 6)
            .item("w")
        assertEquals(2 to 2, widget.spanX to widget.spanY)
        // Bottom-left cell: the bottom row, the hit column.
        assertEquals(1, widget.rank)
    }

    @Test
    fun theIconsInTheWayMoveToTheFreeSlots() {
        val before = model(app("a", 1), app("b", 2), app("c", 4), pageWidget("w", 2, 1))
        val docked = DockSpans.docked(before, "w", hit = 1, grid = row, page = 5 to 6)
        assertEquals(listOf(1, 2), DockSpans.cellsOf(docked, "w", row))
        assertEquals(setOf(0, 3), setOf(docked.item("a").rank, docked.item("b").rank))
        assertEquals(4, docked.item("c").rank)
        assertEquals(before.items.size, docked.items.size)
    }

    @Test
    fun aWidgetFromAPageShrinksToTheRoomLeft() {
        val before = model(app("a", 0), app("b", 1), app("c", 2), app("d", 3), pageWidget("w", 3, 1))
        val docked = DockSpans.docked(before, "w", hit = 4, grid = row, page = 5 to 6)
        assertEquals(listOf(4), DockSpans.cellsOf(docked, "w", row))
        assertEquals(listOf(0, 1, 2, 3), listOf("a", "b", "c", "d").map { docked.item(it).rank })
    }

    @Test
    fun aFullDockRefusesAWidget() {
        val before = model(app("a", 0), app("b", 1), app("c", 2), app("d", 3), app("e", 4), pageWidget("w", 2, 1))
        assertSame(before, DockSpans.docked(before, "w", hit = 2, grid = row, page = 5 to 6))
    }

    @Test
    fun anotherWidgetInTheWayIsNotMoved() {
        val before = model(widget("v", 0, spanX = 5), pageWidget("w", 2, 1))
        assertSame(before, DockSpans.docked(before, "w", hit = 2, grid = row, page = 5 to 6))
    }

    @Test
    fun aStackAndABlurPanelDockLikeAnyWidget() {
        val stack = pageWidget("w", 2, 1).copy(stackStyle = StackStyle())
        val docked = DockSpans.docked(model(stack), "w", hit = 0, grid = row, page = 5 to 6)
        assertEquals(listOf(0, 1), DockSpans.cellsOf(docked, "w", row))
        assertEquals(StackStyle(), docked.item("w").stackStyle)
        val panelClass = com.supernova.launcher.widget.BlurPanels.PROVIDER_CLASS
        val panel = pageWidget("b", 3, 1).copy(widgetProvider = "p/$panelClass")
        assertEquals(true, panel.isBlurPanel)
        val blurred = DockSpans.docked(model(panel), "b", hit = 4, grid = row, page = 5 to 6)
        assertEquals(listOf(2, 3, 4), DockSpans.cellsOf(blurred, "b", row))
    }

    @Test
    fun aPieceOfTheHomeScreenDoesNotDock() {
        val list = pageWidget("w", 2, 1).copy(widgetProvider = com.supernova.launcher.modes.HomePiece.LIST.provider)
        val before = model(list)
        assertSame(before, DockSpans.docked(before, "w", hit = 0, grid = row, page = 5 to 6))
    }

    @Test
    fun theFramesDragMovesIconsAsideAndGivesThemTheirSlotsBack() {
        val before = model(widget("w", 1, spanX = 1), app("a", 2), app("b", 3))
        val home = mapOf("a" to 2, "b" to 3)
        val wide = DockSpans.placed(before, "w", DockSpans.Cells(1, 3, 1), row, home)
        assertEquals(listOf(1, 2, 3), DockSpans.cellsOf(wide, "w", row))
        assertEquals(setOf(0, 4), setOf(wide.item("a").rank, wide.item("b").rank))
        // Narrower again in the same drag: both are back where they were.
        val back = DockSpans.placed(wide, "w", DockSpans.Cells(1, 1, 1), row, home)
        assertEquals(listOf(2, 3), listOf(back.item("a").rank, back.item("b").rank))
        // The left edge dragged left: its own cell moves with it.
        val left = DockSpans.placed(before, "w", DockSpans.Cells(0, 2, 1), row, home)
        assertEquals(listOf(0, 1), DockSpans.cellsOf(left, "w", row))
    }

    @Test
    fun theFrameStopsWhereThereIsNoRoom() {
        val before = model(widget("w", 0, spanX = 2), widget("v", 2, spanX = 3))
        assertSame(before, DockSpans.placed(before, "w", DockSpans.Cells(0, 3, 1), row, emptyMap()))
        val full = model(widget("w", 0), app("a", 1), app("b", 2), app("c", 3), app("d", 4))
        assertSame(full, DockSpans.placed(full, "w", DockSpans.Cells(0, 2, 1), row, mapOf("a" to 1)))
        // Off the page's edge.
        assertSame(before, DockSpans.placed(before, "w", DockSpans.Cells(0, 2, 2), row, emptyMap()))
    }

    @Test
    fun movedAlongTheDockAWidgetKeepsItsSizeOrStays() {
        val before = model(widget("w", 0, spanX = 2), app("a", 2), app("b", 3), app("c", 4))
        val moved = DockSpans.docked(before, "w", hit = 4, grid = row, page = 5 to 6)
        assertEquals(listOf(3, 4), DockSpans.cellsOf(moved, "w", row))
        assertEquals(setOf(0, 1), setOf(moved.item("b").rank, moved.item("c").rank))
        // No room to trade with: another widget fills the rest.
        val full = model(widget("w", 0, spanX = 2), widget("v", 2, spanX = 3))
        assertSame(full, DockSpans.docked(full, "w", hit = 4, grid = row, page = 5 to 6))
    }

    @Test
    fun aNewWidgetIsAddedWithItsId() {
        val added = DockSpans.added(model(app("a", 0)), widget("n", 0, spanX = 4, spanY = 2), hit = 2, grid = row)
        assertEquals(2, added.items.size)
        assertEquals(4 to 1, added.item("n").spanX to added.item("n").spanY)
        assertEquals(7, added.item("n").appWidgetId)
        assertEquals(setOf(0, 1, 2, 3, 4), (DockSpans.cellsOf(added, "n", row) + added.item("a").rank).toSet())
    }

    @Test
    fun resizingGrowsRightAndUpAndBackFromTheEdge() {
        val before = model(widget("w", 3, spanX = 1), app("a", 4))
        val wider = DockSpans.resized(before, "w", 2, 1, row)
        assertEquals(listOf(3, 4), DockSpans.cellsOf(wider, "w", row))
        assertEquals(0, wider.item("a").rank)
        val widest = DockSpans.resized(wider, "w", 3, 1, row)
        assertEquals(listOf(2, 3, 4), DockSpans.cellsOf(widest, "w", row))
        // Up from the bottom row; from the top row, down.
        val top = model(widget("w", 4, spanX = 2))
        assertEquals(listOf(0, 1, 4, 5), DockSpans.cellsOf(DockSpans.resized(top, "w", 2, 2, tall), "w", tall).sorted())
    }

    @Test
    fun resizingIsRefusedWithNoRoom() {
        val before = model(widget("w", 0, spanX = 2), widget("v", 2, spanX = 3))
        assertSame(before, DockSpans.resized(before, "w", 3, 1, row))
    }

    @Test
    fun theSizesOfferedStayInsideTheDock() {
        val one = model(widget("w", 0)).block("w", row)
        assertEquals(setOf(DockSpans.Resize.WIDER), one.resizes(row).keys)
        val whole = model(widget("w", 0, spanX = 4, spanY = 2)).block("w", tall)
        assertEquals(setOf(DockSpans.Resize.NARROWER, DockSpans.Resize.SHORTER), whole.resizes(tall).keys)
    }

    @Test
    fun fewerColumnsDrawAWidgetNarrowerAndKeepWhatIsStored() {
        val model = model(widget("w", 2, spanX = 3))
        val narrow = DockSpans.Grid(columns = 4, rows = 1, pages = 1)
        val block = model.block("w", narrow)
        assertEquals(2 to 1, block.spanX to block.spanY)
        assertEquals(3, block.item.spanX)
        assertEquals(3, model.block("w", row).spanX)
    }

    @Test
    fun aWidgetPastTheLastSlotWaitsLikeAnIcon() {
        val model = model(widget("w", 4, spanX = 1), app("a", 0))
        val small = DockSpans.Grid(columns = 3, rows = 1, pages = 1)
        assertEquals(listOf("a"), DockSpans.shown(model.items, small).map { it.item.id })
        assertEquals(7, model.item("w").appWidgetId)
        assertEquals(listOf(4), DockSpans.cellsOf(model, "w", row))
    }

    @Test
    fun aWidgetNeverCoversAnotherItemsSlot() {
        // As after a change of columns: the ranks mean other cells.
        val model = model(widget("w", 0, spanX = 3, spanY = 2), app("a", 2), widget("v", 5, spanX = 2))
        val blocks = DockSpans.shown(model.items, tall)
        val wide = blocks.first { it.item.id == "w" }
        assertEquals(1 to 2, wide.spanX to wide.spanY)
        val cells = blocks.flatMap { it.cells(tall) }
        assertEquals(cells.size, cells.toSet().size)
        assertEquals(setOf(4, 6), DockSpans.covered(blocks, tall))
    }

    @Test
    fun anIconDroppedOnAWidgetTakesAFreeSlotOfThatPage() {
        val model = model(widget("w", 0, spanX = 3), app("a", 3))
        assertEquals(4, DockSpans.landing(model, 1, "x", row))
        assertEquals(4, DockSpans.landing(model, 0, "x", row))
        assertEquals(3, DockSpans.landing(model, 3, "x", row))
        // Its own slot counts as free: it is the one moving.
        assertEquals(3, DockSpans.landing(model, 2, "a", row))
        val full = model(widget("w", 0, spanX = 4), app("a", 4))
        assertNull(DockSpans.landing(full, 1, "x", row))
    }

    @Test
    fun aSecondPagesCellsAreItsOwn() {
        val model = model(app("a", 8), pageWidget("w", 2, 2))
        val docked = DockSpans.docked(model, "w", hit = 12, grid = tall, page = 5 to 6)
        assertEquals(listOf(8, 9, 12, 13), DockSpans.cellsOf(docked, "w", tall).sorted())
        assertEquals(10, docked.item("a").rank)
    }
}
