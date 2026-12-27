package com.supernova.launcher.data

import com.supernova.launcher.data.WorkspaceGeometry.ReorderMove
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

// The cells the drag grid shows as free (CellMap).
class CellMapTest {

    private fun icon(id: String, cellX: Int, cellY: Int) = LauncherItem(
        id = id, itemType = ItemType.APP, page = 0, cellX = cellX, cellY = cellY, label = id
    )

    private fun widget(id: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int) = LauncherItem(
        id = id, itemType = ItemType.WIDGET, page = 0, cellX = cellX, cellY = cellY, spanX = spanX, spanY = spanY
    )

    // The page as drawn: # taken, . free.
    private fun CellMap.picture(): String = (0 until rows).joinToString("\n") { row ->
        (0 until cols).joinToString("") { col -> if (isTaken(col, row)) "#" else "." }
    }

    private fun page(
        vararg items: LauncherItem,
        leaveOut: Set<String> = emptySet(),
        moves: List<ReorderMove> = emptyList()
    ): String {
        val model = LauncherModel(version = CURRENT_MODEL_VERSION, items = items.toList())
        return CellMap().apply { fill(model, 0, 4 to 3, leaveOut, moves) }.picture()
    }

    @Before
    @After
    fun overlapOff() {
        WorkspaceGeometry.allowWidgetOverlap = false
    }

    @Test
    fun anItemTakesItsSpan() {
        assertEquals("#...\n..##\n..##", page(icon("a", 0, 0), widget("w", 2, 1, 2, 2)))
    }

    @Test
    fun otherPagesAndTheDockTakeNothing() {
        val docked = icon("d", 1, 0).copy(container = ContainerType.DOCK)
        assertEquals("....\n....\n....", page(icon("a", 0, 0).copy(page = 1), docked))
    }

    // Halfway into a cell is into it.
    @Test
    fun aCellCoveredInPartIsTaken() {
        val between = icon("a", 1, 0).copy(workspaceX = 2f / 4, workspaceY = 0.5f / 3)
        assertEquals(".##.\n....\n....", page(between))
    }

    // An eighth of a cell, the finest step of Grid precision, counts too.
    @Test
    fun soIsOneCoveredByAnEighth() {
        val fine = WorkspaceGeometry.widgetOn(widget("w", 0, 0, 1, 1), WorkspaceGeometry.CellRect(0f, 0f, 1.125f, 1f))
        assertEquals("##..\n....\n....", page(fine))
    }

    @Test
    fun aLargeIconTakesAllItsCells() {
        val large = icon("a", 1, 1).copy(spanX = 2, spanY = 2, workspaceX = 2f / 4, workspaceY = 2f / 3)
        assertEquals("....\n.##.\n.##.", page(large))
    }

    @Test
    fun theDraggedItemsOwnCellsAreFree() {
        assertEquals("....\n...#\n....", page(widget("w", 0, 0, 3, 1), icon("a", 3, 1), leaveOut = setOf("w")))
    }

    // What Fine positioning put past the edge takes only its part on the page.
    @Test
    fun aWidgetOverTheEdgeTakesItsPartOnTheGrid() {
        val over = WorkspaceGeometry.widgetOverhanging(
            widget("w", 0, 0, 2, 1), WorkspaceGeometry.CellRect(-0.5f, -0.5f, 1.5f, 0.5f), 4, 3
        )
        assertEquals("##..\n....\n....", page(over))
    }

    @Test
    fun aPushPreviewTakesTheCellsItMovedTo() {
        assertEquals(".#..\n....\n....", page(icon("a", 0, 0), moves = listOf(ReorderMove("a", 1, 0))))
    }

    // With Widget overlap on, a widget's cells are free to drop on.
    @Test
    fun widgetsUnderOtherItemsLeaveTheirCellsFree() {
        WorkspaceGeometry.allowWidgetOverlap = true
        assertEquals("...#\n....\n....", page(widget("w", 0, 0, 2, 2), icon("a", 3, 0)))
    }

    // Filled again for a smaller page, nothing of the larger one is left.
    @Test
    fun aSmallerGridStartsClean() {
        val model = LauncherModel(version = CURRENT_MODEL_VERSION, items = listOf(widget("w", 0, 0, 4, 3)))
        val cells = CellMap().apply { fill(model, 0, 4 to 3, emptySet()) }
        cells.fill(model, 1, 2 to 2, emptySet())
        assertEquals("..\n..", cells.picture())
    }
}
