package com.jwlei.nebula.data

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
        val panelClass = com.jwlei.nebula.widget.BlurPanels.PROVIDER_CLASS
        val panel = pageWidget("b", 3, 1).copy(widgetProvider = "p/$panelClass")
        assertEquals(true, panel.isBlurPanel)
        val blurred = DockSpans.docked(model(panel), "b", hit = 4, grid = row, page = 5 to 6)
        assertEquals(listOf(2, 3, 4), DockSpans.cellsOf(blurred, "b", row))
    }

    @Test
    fun aPieceOfTheHomeScreenDoesNotDock() {
        val list = pageWidget("w", 2, 1).copy(widgetProvider = com.jwlei.nebula.modes.HomePiece.LIST.provider)
        val before = model(list)
        assertSame(before, DockSpans.docked(before, "w", hit = 0, grid = row, page = 5 to 6))
    }

    @Test
    fun theFramesDragMovesIconsAsideAndGivesThemTheirSlotsBack() {
        val before = model(widget("w", 1, spanX = 1), app("a", 2), app("b", 3))
        val home = DockSpans.DragStart(mapOf("a" to 2, "b" to 3))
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
        assertSame(before, DockSpans.placed(before, "w", DockSpans.Cells(0, 3, 1), row, DockSpans.DragStart()))
        val full = model(widget("w", 0), app("a", 1), app("b", 2), app("c", 3), app("d", 4))
        val start = DockSpans.DragStart(mapOf("a" to 1))
        assertSame(full, DockSpans.placed(full, "w", DockSpans.Cells(0, 2, 1), row, start))
        // Off the page's edge.
        assertSame(before, DockSpans.placed(before, "w", DockSpans.Cells(0, 2, 2), row, DockSpans.DragStart()))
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
        assertEquals(setOf(0, 4, 5, 6), DockLayers.covered(blocks, tall))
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

    // --- Dropping on a taken spot, as on a page.

    private val widgets = row.copy(overlap = DockSpans.Overlap.WIDGETS)
    private val anything = row.copy(overlap = DockSpans.Overlap.ANYTHING)

    private fun panel(id: String, rank: Int, spanX: Int, spanY: Int = 1) = widget(id, rank, spanX, spanY)
        .copy(widgetProvider = "p/${com.jwlei.nebula.widget.BlurPanels.PROVIDER_CLASS}")

    private fun LauncherModel.order() = items.map { it.id }

    @Test
    fun theChoiceIsReadFromTheTwoStoredSwitches() {
        fun of(overWidgets: Boolean, overAnything: Boolean) =
            DockSpans.Overlap.of(
                LauncherPrefs(
                    widgets = WidgetPrefs(widgetOverlap = overWidgets),
                    home = HomePrefs(overlapWhenPlacing = overAnything)
                )
            )
        assertEquals(DockSpans.Overlap.NONE, of(overWidgets = false, overAnything = false))
        assertEquals(DockSpans.Overlap.WIDGETS, of(overWidgets = true, overAnything = false))
        assertEquals(DockSpans.Overlap.ANYTHING, of(overWidgets = false, overAnything = true))
        assertEquals(DockSpans.Overlap.ANYTHING, of(overWidgets = true, overAnything = true))
    }

    @Test
    fun overWidgetsAWidgetLandsOnAnotherAndIconsStillStepAside() {
        val before = model(pageWidget("w", 3, 1), widget("v", 0, spanX = 3), app("a", 3))
        val docked = DockSpans.docked(before, "w", hit = 2, grid = widgets, page = 5 to 6)
        assertEquals(listOf(1, 2, 3), DockSpans.cellsOf(docked, "w", widgets))
        // Neither is drawn smaller, and the dropped one is on top.
        assertEquals(listOf(0, 1, 2), DockSpans.cellsOf(docked, "v", widgets))
        assertEquals("w", docked.items.last { it.itemType == ItemType.WIDGET }.id)
        // To the slot with nothing in it, not onto the widget.
        assertEquals(4, docked.item("a").rank)
        // Refused with nothing allowed.
        assertSame(before, DockSpans.docked(before, "v", hit = 9, grid = row, page = 5 to 6))
        val full = model(pageWidget("w", 1, 1), widget("v", 0, spanX = 5))
        assertSame(full, DockSpans.docked(full, "w", hit = 2, grid = row, page = 5 to 6))
    }

    @Test
    fun anIconWithNoEmptySlotLeftStepsOntoAWidgetAndShows() {
        val before = model(app("a", 4), pageWidget("w", 1, 1), widget("v", 0, spanX = 4))
        val docked = DockSpans.docked(before, "w", hit = 4, grid = widgets, page = 5 to 6)
        assertEquals(0, docked.item("a").rank)
        assertEquals("a", DockLayers.topAt(docked, 0, null, widgets)?.id)
    }

    @Test
    fun overAnythingNothingStepsAside() {
        val before = model(pageWidget("w", 3, 1), app("a", 1), app("b", 2), widget("v", 3, spanX = 2))
        val docked = DockSpans.docked(before, "w", hit = 2, grid = anything, page = 5 to 6)
        assertEquals(listOf(1, 2, 3), DockSpans.cellsOf(docked, "w", anything))
        assertEquals(listOf(1, 2, 3), listOf("a", "b", "v").map { docked.item(it).rank })
        assertEquals(listOf("a", "b", "v", "w"), docked.order())
    }

    @Test
    fun aBlurPanelLiesOverAndUnderAnythingWithEveryChoice() {
        val fromPage = pageWidget("p", 5, 1).copy(widgetProvider = panel("p", 0, 5).widgetProvider)
        val icons = model(app("a", 0), app("b", 1), app("c", 2), app("d", 3), app("e", 4), fromPage)
        val docked = DockSpans.docked(icons, "p", hit = 2, grid = row, page = 5 to 6)
        assertEquals(listOf(0, 1, 2, 3, 4), DockSpans.cellsOf(docked, "p", row))
        assertEquals(listOf(0, 1, 2, 3, 4), listOf("a", "b", "c", "d", "e").map { docked.item(it).rank })
        val under = model(panel("p", 0, 5), pageWidget("w", 2, 1))
        val over = DockSpans.docked(under, "w", hit = 0, grid = row, page = 5 to 6)
        assertEquals(listOf(0, 1), DockSpans.cellsOf(over, "w", row))
        assertEquals(5, over.block("p", row).spanX)
        assertEquals(3, DockSpans.landing(under, 3, "x", row))
    }

    @Test
    fun anIconLandsOnAWidgetWhereThatIsAllowed() {
        val model = model(app("x", 4), app("a", 3), widget("w", 0, spanX = 3))
        assertEquals(1, DockSpans.landing(model, 1, "x", widgets))
        assertEquals(1, DockSpans.landing(model, 1, "x", anything))
        // On top of the widget, though it stood before it in the list.
        val moved = LauncherRepository.movedToDock(model, "x", 0)
        assertEquals(listOf(0, 0), listOf(moved.item("x").rank, moved.item("w").rank))
        assertEquals("x", DockLayers.raised(model, moved, "x", widgets).order().last())
        // On an icon: trades places over widgets only, lies on it over anything.
        val traded = LauncherRepository.movedToDock(model, "x", 3)
        assertEquals(listOf(3, 4), listOf(traded.item("x").rank, traded.item("a").rank))
        val over = DockLayers.laidOver(model, "x", 3)
        assertEquals(listOf(3, 3), listOf(over.item("x").rank, over.item("a").rank))
    }

    @Test
    fun anIconTradedOntoAWidgetIsOnTopOfIt() {
        val before = model(app("a", 4), widget("w", 0, spanX = 2), app("x", 1))
        val after = DockLayers.raised(before, LauncherRepository.movedToDock(before, "x", 4), "x", widgets)
        assertEquals(1, after.item("a").rank)
        assertEquals("a", DockLayers.topAt(after, 1, null, widgets)?.id)
    }

    @Test
    fun theFrameGrowsOverWhatMayBeLainOver() {
        val before = model(widget("w", 0, spanX = 2), widget("v", 2, spanX = 2), app("a", 4))
        fun grown(grid: DockSpans.Grid, wide: Int) = DockSpans.placed(
            before, "w", DockSpans.Cells(0, wide, 1), grid, DockSpans.DragStart.of(before, "w", grid)
        )
        assertSame(before, grown(row, 3))
        val wide = grown(widgets, 4)
        assertEquals(listOf(0, 1, 2, 3), DockSpans.cellsOf(wide, "w", widgets))
        assertEquals(listOf(2, 3), DockSpans.cellsOf(wide, "v", widgets))
        assertEquals(before.order(), wide.order())
        // On top of anything the icon keeps its cell; over widgets only it has nowhere to step to.
        assertEquals(listOf(0, 1, 2, 3, 4), DockSpans.cellsOf(grown(anything, 5), "w", anything))
        assertEquals(4, grown(anything, 5).item("a").rank)
        assertSame(before, grown(widgets, 5))
    }

    @Test
    fun anIconAlreadyOnTheWidgetStaysWhenItIsResized() {
        val before = model(widget("w", 0, spanX = 2), app("a", 1), app("b", 2))
        val start = DockSpans.DragStart.of(before, "w", widgets)
        assertEquals(setOf("a"), start.under)
        val wide = DockSpans.placed(before, "w", DockSpans.Cells(0, 3, 1), widgets, start)
        assertEquals(listOf(1, 3), listOf(wide.item("a").rank, wide.item("b").rank))
        val back = DockSpans.placed(wide, "w", DockSpans.Cells(0, 1, 1), widgets, start)
        assertEquals(listOf(1, 2), listOf(back.item("a").rank, back.item("b").rank))
        assertEquals(1, DockSpans.resized(before, "w", 3, 1, widgets).item("a").rank)
    }

    @Test
    fun frontAndBackSwapTwoThatShareCells() {
        val before = model(panel("p", 0, 4), widget("w", 1, spanX = 2), app("a", 4))
        val low = DockLayers.stacking(before, "p", row)
        assertEquals(false to true, low.below to low.above)
        val high = DockLayers.stacking(before, "w", row)
        assertEquals(true to false, high.below to high.above)
        val alone = DockLayers.stacking(before, "a", row)
        assertEquals(false to false, alone.below to alone.above)
        assertEquals("w", DockLayers.topAt(before, 1, null, row)?.id)
        val sent = before.copy(items = WorkspaceGeometry.restacked(before.items, "w", toFront = false))
        assertEquals("p", DockLayers.topAt(sent, 1, null, row)?.id)
        val brought = sent.copy(items = WorkspaceGeometry.restacked(sent.items, "w", toFront = true))
        assertEquals("w", DockLayers.topAt(brought, 1, null, row)?.id)
        // Drawn in that order, whatever their ranks are.
        assertEquals(listOf("w", "p", "a"), DockSpans.shown(sent.items, row).map { it.item.id })
    }

    @Test
    fun aSmallerDockKeepsItemsThatLieOverEachOther() {
        val model = model(panel("p", 0, 5), widget("w", 1, spanX = 3), app("a", 1), app("b", 1))
        val narrow = DockSpans.Grid(columns = 3, rows = 1, pages = 1, overlap = DockSpans.Overlap.ANYTHING)
        val blocks = DockSpans.shown(model.items, narrow)
        assertEquals(listOf("p" to 3, "w" to 2, "a" to 1, "b" to 1), blocks.map { it.item.id to it.spanX })
        assertEquals("b", DockLayers.inSlots(blocks).getValue(1).item.id)
        // With nothing allowed the widget gives way as ever, the panel doesn't, and all are drawn.
        val strict = DockSpans.shown(model.items, narrow.copy(overlap = DockSpans.Overlap.NONE))
        assertEquals(4, strict.size)
        assertEquals(3, strict.first { it.item.id == "p" }.spanX)
        // Rows taken away: each still has a slot or waits, none is dropped.
        val rows = DockRows.regrid(model(panel("p", 4, 4), widget("w", 4, spanX = 2), app("a", 0)), 4, 2, 1, 1)
        assertEquals(setOf(0, 1, 2), rows.items.map { it.rank }.toSet())
    }

    @Test
    fun anUndoPutsAnItemBackOnTheWidgetItLayOn() {
        val left = model(panel("p", 0, 5), app("b", 1))
        val back = LauncherRepository.restored(left, listOf(app("a", 0)), 5, 6, dockSlots = 5)
        assertEquals(0, back.item("a").rank)
        val panelBack = LauncherRepository.restored(model(app("a", 0)), listOf(panel("p", 0, 5)), 5, 6, dockSlots = 5)
        assertEquals(0, panelBack.item("p").rank)
        // A widget that keeps others off its slot still does.
        val taken = LauncherRepository.restored(model(widget("w", 0)), listOf(app("a", 0)), 5, 6, dockSlots = 5)
        assertEquals(1, taken.item("a").rank)
    }

    @Test
    fun aFolderIsMadeWithTheIconAndNotTheWidgetInItsSlot() {
        val model = model(app("a", 1), widget("w", 1), app("x", 3))
        assertEquals("a", DockFolders.target(model, model.item("x"), 1)?.id)
        assertNull(DockFolders.target(model(widget("w", 1), app("x", 3)), app("x", 3), 1))
    }

    // A dock of five rows folded to its bottom two (Grid.fold): rows 0 and 1
    // are one band, rows 2 to 4 the other. Four columns, so row r starts at
    // rank 4 * r.
    private val folded = DockSpans.Grid(columns = 4, rows = 5, pages = 1, fold = 2)

    @Test
    fun aBlockIsHeldOnOneSideOfTheFold() {
        assertEquals(true, folded.holds(0, 1, 2))
        assertEquals("from the bottom row over the fold", false, folded.holds(0, 1, 3))
        assertEquals("from the row under the fold over it", false, folded.holds(4, 1, 2))
        assertEquals(true, folded.holds(8, 4, 3))
        assertEquals("out of the top", false, folded.holds(12, 1, 3))
        // One band where the dock doesn't fold.
        assertEquals(true, DockSpans.Grid(columns = 4, rows = 5, pages = 1).holds(0, 1, 5))
    }

    @Test
    fun theGridOfThePrefsHasTheRowsAlwaysShowingAsItsFold() {
        val expands = DockPrefs(dockRows = 2, dockExpandable = true, dockExpandedRows = 5)
        val folding = DockSpans.Grid.of(LauncherPrefs(dock = expands))
        assertEquals(5 to 2, folding.rows to folding.fold)
        val plain = DockSpans.Grid.of(LauncherPrefs(dock = DockPrefs(dockRows = 3)))
        assertEquals(3 to 3, plain.rows to plain.fold)
    }

    @Test
    fun aDroppedWidgetIsAsTallAsTheBandItIsDroppedIn() {
        val before = model(pageWidget("w", 2, 4))
        val low = DockSpans.docked(before, "w", hit = 5, grid = folded, page = 5 to 6).item("w")
        assertEquals(2 to 2, low.spanX to low.spanY)
        assertEquals("the bottom row", 1, low.rank)
        val high = DockSpans.docked(before, "w", hit = 13, grid = folded, page = 5 to 6).item("w")
        assertEquals(2 to 3, high.spanX to high.spanY)
        assertEquals("the first row over the fold", 9, high.rank)
        // A lower one around the top row of its band stays under the fold.
        val under = DockSpans.docked(model(pageWidget("v", 1, 2)), "v", hit = 4, grid = folded, page = 5 to 6)
        assertEquals(listOf(0, 4), DockSpans.cellsOf(under, "v", folded))
        val picked = DockSpans.added(model(), widget("n", 0, spanX = 1, spanY = 5), hit = 0, grid = folded)
        assertEquals(2, picked.item("n").spanY)
    }

    @Test
    fun aWidgetMovedAcrossTheFoldIsFittedToItsNewBand() {
        val before = model(widget("w", 8, spanX = 2, spanY = 3))
        val moved = DockSpans.docked(before, "w", hit = 0, grid = folded, page = 5 to 6).item("w")
        assertEquals(0, moved.rank)
        assertEquals(2 to 2, moved.spanX to moved.spanY)
    }

    @Test
    fun resizingStopsAtTheFold() {
        val low = model(widget("w", 4))
        val grown = DockSpans.resized(low, "w", 1, 3, folded).item("w")
        assertEquals("two tall, grown down from the fold", 0 to 2, grown.rank to grown.spanY)
        val high = model(widget("w", 16))
        val whole = DockSpans.resized(high, "w", 1, 5, folded).item("w")
        assertEquals("the upper band's three rows", 8 to 3, whole.rank to whole.spanY)
        // The frame's steps: none over the fold, from either side.
        val start = DockSpans.DragStart()
        assertSame(low, DockSpans.placed(low, "w", DockSpans.Cells(4, 1, 2), folded, start))
        assertSame(high, DockSpans.placed(high, "w", DockSpans.Cells(4, 1, 4), folded, start))
        assertEquals(2, DockSpans.placed(low, "w", DockSpans.Cells(0, 1, 2), folded, start).item("w").spanY)
    }

    @Test
    fun theSizesOfferedStayInsideTheBand() {
        val low = model(widget("w", 0, spanY = 2)).block("w", folded)
        assertEquals(setOf(DockSpans.Resize.WIDER, DockSpans.Resize.SHORTER), low.resizes(folded).keys)
        val high = model(widget("w", 8, spanY = 2)).block("w", folded)
        assertEquals(true, DockSpans.Resize.TALLER in high.resizes(folded))
    }

    // After the fold moved, or from a backup made with another: nothing is
    // stored for it, so the height comes back with the room.
    @Test
    fun aStoredWidgetOverTheFoldIsDrawnUpToIt() {
        val stored = model(widget("w", 4, spanY = 3))
        assertEquals(1, stored.block("w", folded).spanY)
        assertEquals(3, stored.item("w").spanY)
        assertEquals(3, stored.block("w", folded.copy(fold = 5)).spanY)
    }

    // The frame starts from the size drawn (DockResize.cellsOf), and a step
    // stores what it asks for.
    @Test
    fun aWidgetDrawnShorterIsResizedFromItsDrawnSize() {
        val stored = model(widget("w", 0, spanY = 4))
        val drawn = stored.block("w", folded)
        assertEquals(2, drawn.spanY)
        assertEquals(setOf(DockSpans.Resize.WIDER, DockSpans.Resize.SHORTER), drawn.resizes(folded).keys)
        val wider = DockSpans.placed(
            stored, "w", DockSpans.Cells(drawn.rank, 2, drawn.spanY), folded, DockSpans.DragStart()
        ).item("w")
        assertEquals(2 to 2, wider.spanX to wider.spanY)
    }
}
