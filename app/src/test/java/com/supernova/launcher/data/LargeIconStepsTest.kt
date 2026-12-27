package com.supernova.launcher.data

import com.supernova.launcher.data.WorkspaceGeometry.CellRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// A large icon in Grid precision's steps (#19): parts of a cell wide and
// tall, never less than one, and the same as before on whole cells.
class LargeIconStepsTest {

    private val grid = LargeIcons.Grid(COLS, ROWS, steps = WidgetUnits.Steps(4, 4))

    private fun app(id: String, x: Int, y: Int) = LauncherItem(
        id = id, itemType = ItemType.APP, label = id, cellX = x, cellY = y,
        workspaceX = (x + 0.5f) / COLS, workspaceY = (y + 0.5f) / ROWS
    )

    private fun model(vararg items: LauncherItem) =
        LauncherModel(version = CURRENT_MODEL_VERSION, items = items.toList())

    private fun LauncherModel.item(id: String) = items.first { it.id == id }

    private fun rect(item: LauncherItem) = WorkspaceGeometry.itemRect(item, COLS, ROWS)

    private fun resized(rect: CellRect, vararg others: LauncherItem) =
        LargeIcons.withCells(model(app("a", 0, 0), *others), "a", rect, grid)

    private fun large(rect: CellRect) = resized(rect)!!.item("a")

    @Before
    fun strictPlacement() {
        WorkspaceGeometry.allowWidgetOverlap = false
        WorkspaceGeometry.allowPlacementOverlap = false
    }

    @Test
    fun `it keeps the part of a cell it is sized to`() {
        val next = resized(CellRect(0f, 0f, 1.5f, 2.25f))!!
        assertEquals(CellRect(0f, 0f, 1.5f, 2.25f), rect(next.item("a")))
        assertTrue(next.item("a").isLargeIcon)
        assertSame(next, WorkspaceGeometry.fitted(next, COLS, ROWS))
    }

    @Test
    fun `less than a cell is refused`() {
        assertNull(resized(CellRect(0f, 0f, 0.75f, 1f)))
        assertNull(resized(CellRect(0f, 0f, 2f, 0.5f)))
    }

    @Test
    fun `whole cells are stored as they were`() {
        val item = large(CellRect(0f, 0f, 2f, 2f))
        assertEquals(listOf(2, 2, 1, 1), listOf(item.spanX, item.spanY, item.unitsX, item.unitsY))
        assertNotNull(item.workspaceX)
    }

    @Test
    fun `back at one cell it is an ordinary icon on a whole one`() {
        val fine = resized(CellRect(0.25f, 0f, 1.75f, 1f))!!
        val small = LargeIcons.withCells(fine, "a", CellRect(0.75f, 0f, 1.75f, 1f), grid)!!.item("a")
        assertFalse(small.isLargeIcon)
        assertFalse(WidgetUnits.fine(small))
        assertEquals(CellRect(1f, 0f, 2f, 1f), rect(small))
    }

    @Test
    fun `an icon it reaches into moves aside`() {
        val next = resized(CellRect(0f, 0f, 1.25f, 1f), app("b", 1, 0))!!
        assertTrue(WorkspaceGeometry.isAreaFree(next, 0, rect(next.item("b")), COLS, ROWS, setOf("b")))
    }

    @Test
    fun `a drop lands on the nearest step and stays on the grid`() {
        val item = large(CellRect(0f, 0f, 1.5f, 1f))
        assertEquals(CellRect(1.25f, 2f, 2.75f, 3f), LargeIcons.dropRect(item, 2.05f, 2.55f, grid))
        assertEquals(CellRect(2.5f, 0f, 4f, 1f), LargeIcons.dropRect(item, 9f, -1f, grid))
    }

    @Test
    fun `let go it is stored where it was shown`() {
        val item = large(CellRect(0f, 0f, 1.5f, 1f))
        val shown = LargeIcons.dropRect(item, 2.05f, 2.55f, grid)
        val dropped = LargeIconSteps.droppedAt(
            item, (shown.left + shown.right) / 2f / COLS, (shown.top + shown.bottom) / 2f / ROWS, grid
        )
        assertEquals(shown, rect(dropped))
    }

    @Test
    fun `pushed aside it keeps its size`() {
        val pushed = model(large(CellRect(0f, 0f, 1.5f, 1f)))
        val moves = WorkspaceGeometry.solveReorder(pushed, 0, CellRect(0f, 0f, 1f, 1f), COLS, ROWS, emptySet())!!
        val next = LauncherRepository.applyDisplacement(pushed, moves, null, COLS, ROWS)!!.item("a")
        assertEquals(1.5f, next.cellsWide, 0f)
    }

    @Test
    fun `in the dock it is one size, and gives its place to the icon there`() {
        val item = large(CellRect(0.5f, 1f, 2f, 2f))
        val docked = LauncherItem(id = "d", itemType = ItemType.APP, container = ContainerType.DOCK)
        val next = LargeIcons.withSmallIconsOffDesktop(
            LauncherRepository.movedToDock(model(item, docked), "a", 0)
        )
        val small = next.item("a")
        assertEquals(listOf(1, 1, 1, 1), listOf(small.spanX, small.spanY, small.unitsX, small.unitsY))
        assertFalse(small.halfCells)
        assertEquals(CellRect(1f, 1f, 2f, 2f), rect(next.item("d")))
    }

    @Test
    fun `on a smaller grid it is shown inside it, on whole cells`() {
        val item = large(CellRect(2.5f, 0f, 4f, 1.25f))
        val shown = rect(WorkspaceGeometry.fitted(model(item), 3, ROWS).item("a"))
        assertEquals(CellRect(1f, 0f, 3f, 2f), shown)
    }

    private companion object {
        const val COLS = 4
        const val ROWS = 5
    }
}
