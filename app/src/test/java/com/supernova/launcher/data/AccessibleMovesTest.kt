package com.supernova.launcher.data

import com.supernova.launcher.data.AccessibleMoves.Move
import com.supernova.launcher.data.AccessibleMoves.Target
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibleMovesTest {

    private val dockSlots = 4
    private val grid = AccessibleMoves.Grid(cols = 4, rows = 5, dockSlots = dockSlots)

    private fun app(id: String, page: Int, x: Int, y: Int) = LauncherItem(
        id = id, itemType = ItemType.APP, container = ContainerType.WORKSPACE, page = page, cellX = x, cellY = y
    )

    private fun dock(id: String, rank: Int) = LauncherItem(
        id = id, itemType = ItemType.APP, container = ContainerType.DOCK, rank = rank
    )

    private fun target(model: LauncherModel, item: LauncherItem, move: Move, homePage: Int = 0) =
        AccessibleMoves.target(model, item, move, grid, homePage)

    @Test
    fun `a step lands on the free cell beside the icon`() {
        val icon = app("a", 0, 1, 1)
        val model = LauncherModel(items = listOf(icon))
        assertEquals(Target.Cell(0, 2, 1), target(model, icon, Move.RIGHT))
        assertEquals(Target.Cell(0, 1, 0), target(model, icon, Move.UP))
    }

    @Test
    fun `a step onto another icon doesn't happen, so nothing merges into a folder`() {
        val icon = app("a", 0, 1, 1)
        val model = LauncherModel(items = listOf(icon, app("b", 0, 2, 1)))
        assertNull(target(model, icon, Move.RIGHT))
    }

    @Test
    fun `moves off the grid or past the last page aren't offered`() {
        val corner = app("a", 0, 0, 0)
        val model = LauncherModel(pageCount = 1, items = listOf(corner))
        val offered = AccessibleMoves.offered(model, corner, grid)
        assertEquals(listOf(Move.RIGHT, Move.DOWN, Move.TO_DOCK), offered)
    }

    @Test
    fun `a page move takes the first free cell of that page`() {
        val icon = app("a", 0, 3, 3)
        val model = LauncherModel(pageCount = 2, items = listOf(icon, app("b", 1, 0, 0)))
        assertTrue(Move.NEXT_PAGE in AccessibleMoves.offered(model, icon, grid))
        assertEquals(Target.Cell(1, 1, 0), target(model, icon, Move.NEXT_PAGE))
    }

    @Test
    fun `the dock takes an icon in its first free slot, and none when it is full`() {
        val icon = app("a", 0, 0, 0)
        val roomy = LauncherModel(items = listOf(icon, dock("d0", 0), dock("d2", 2)))
        assertEquals(Target.Dock(1), target(roomy, icon, Move.TO_DOCK))

        val full = LauncherModel(items = listOf(icon) + (0 until dockSlots).map { dock("d$it", it) })
        assertNull(target(full, icon, Move.TO_DOCK))
    }

    @Test
    fun `a dock icon moves out to the page in view`() {
        val docked = dock("d", 0)
        val model = LauncherModel(pageCount = 2, items = listOf(docked, app("b", 1, 0, 0)))
        assertEquals(listOf(Move.LATER, Move.TO_HOME), AccessibleMoves.offered(model, docked, grid))
        assertEquals(Target.Cell(1, 1, 0), target(model, docked, Move.TO_HOME, homePage = 1))
    }

    @Test
    fun `an icon moves along the dock slot by slot, onto the icon it trades places with`() {
        val icons = (0 until dockSlots).map { dock("d$it", it) }
        val model = LauncherModel(items = icons)
        assertEquals(Target.Dock(0), target(model, icons[1], Move.EARLIER))
        assertEquals(Target.Dock(2), target(model, icons[1], Move.LATER))

        val moved = LauncherRepository.movedToDock(model, "d1", 2)
        assertEquals(
            listOf("d0", "d2", "d1", "d3"),
            moved.items.sortedBy { it.rank }.map { it.id }
        )
    }

    @Test
    fun `the dock's ends offer no move past them`() {
        val first = dock("a", 0)
        val last = dock("b", dockSlots - 1)
        val model = LauncherModel(items = listOf(first, last))
        assertEquals(listOf(Move.LATER, Move.TO_HOME), AccessibleMoves.offered(model, first, grid))
        assertEquals(listOf(Move.EARLIER, Move.TO_HOME), AccessibleMoves.offered(model, last, grid))
    }

    // Three pages, on screen from left to right: 2, 0, 1 (DockPages).
    @Test
    fun `a paged dock is moved along in the order its pages are on screen`() {
        val paged = AccessibleMoves.Grid(cols = 4, rows = 5, dockSlots = 12, dockPages = 3)
        assertEquals(Target.Dock(4), paged.dockSlotBeside(3, 1))
        assertEquals(Target.Dock(11), paged.dockSlotBeside(0, -1))
        assertNull(paged.dockSlotBeside(8, -1))
        assertNull(paged.dockSlotBeside(7, 1))
    }

    // Ranks count from the bottom row up; a screen reader reads from the top.
    @Test
    fun `a dock of two rows is moved along from the top row to the bottom one`() {
        val rows = AccessibleMoves.Grid(cols = 4, rows = 5, dockSlots = 8, dockRows = 2)
        assertNull(rows.dockSlotBeside(4, -1))
        assertEquals(Target.Dock(5), rows.dockSlotBeside(4, 1))
        assertEquals(Target.Dock(0), rows.dockSlotBeside(7, 1))
        assertEquals(Target.Dock(7), rows.dockSlotBeside(0, -1))
        assertNull(rows.dockSlotBeside(3, 1))
    }

    private fun widgetOn(page: Int, spanX: Int, spanY: Int) = LauncherItem(
        id = "w", itemType = ItemType.WIDGET, container = ContainerType.WORKSPACE, page = page,
        spanX = spanX, spanY = spanY
    )

    @Test
    fun `a widget is offered the pages beside its own, and no others`() {
        fun offered(page: Int, pages: Int) = widgetOn(page, 2, 2).let {
            AccessibleMoves.offered(LauncherModel(pageCount = pages, items = listOf(it)), it, grid)
        }
        assertEquals(emptyList<Move>(), offered(page = 0, pages = 1))
        assertEquals(listOf(Move.NEXT_PAGE), offered(page = 0, pages = 3))
        assertEquals(listOf(Move.PREVIOUS_PAGE, Move.NEXT_PAGE), offered(page = 1, pages = 3))
        assertEquals(listOf(Move.PREVIOUS_PAGE), offered(page = 2, pages = 3))
    }

    @Test
    fun `a widget lands on the first area of the page that fits all of it`() {
        val widget = widgetOn(0, 3, 2)
        val model = LauncherModel(pageCount = 2, items = listOf(widget, app("a", 1, 1, 0)))
        val area = Target.Area(1, WorkspaceGeometry.cellRect(0, 1, 3, 2))
        assertEquals(area, target(model, widget, Move.NEXT_PAGE))
    }

    @Test
    fun `a widget on half cells keeps its size on the next page`() {
        val widget = WidgetUnits.withSteps(widgetOn(0, 3, 3), WidgetUnits.HALVES)
        val model = LauncherModel(pageCount = 2, items = listOf(widget))
        val area = Target.Area(1, WorkspaceGeometry.CellRect(0f, 0f, 1.5f, 1.5f))
        assertEquals(area, target(model, widget, Move.NEXT_PAGE))
    }

    @Test
    fun `a widget stays where it is when no area of the page fits it`() {
        val widget = widgetOn(0, 4, 3)
        val model = LauncherModel(pageCount = 2, items = listOf(widget, app("a", 1, 0, 2)))
        assertTrue(Move.NEXT_PAGE in AccessibleMoves.offered(model, widget, grid))
        assertNull(target(model, widget, Move.NEXT_PAGE))
    }

    @Test
    fun `a widget stack isn't offered a page`() {
        val stack = widgetOn(0, 2, 2).copy(appWidgetId = 1, stacked = listOf(StackedWidget(2, "p/c", "B", 0L)))
        val model = LauncherModel(pageCount = 2, items = listOf(stack))
        assertEquals(emptyList<Move>(), AccessibleMoves.offered(model, stack, grid))
    }
}
