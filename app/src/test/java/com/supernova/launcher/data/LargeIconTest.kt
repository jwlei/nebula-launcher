package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// A desktop icon or folder resized to more than one cell (LargeIcons,
// WorkspaceGeometry spans).
class LargeIconTest {

    private val cols = 5
    private val rows = 6
    private val grid = LargeIcons.Grid(cols, rows)

    private fun icon(id: String, cellX: Int, cellY: Int, span: Int = 1, type: ItemType = ItemType.APP) =
        LauncherItem(
            id = id, itemType = type, cellX = cellX, cellY = cellY, label = id, spanX = span, spanY = span,
            workspaceX = (cellX + span / 2f) / cols, workspaceY = (cellY + span / 2f) / rows
        )

    private fun model(vararg items: LauncherItem) =
        LauncherModel(version = CURRENT_MODEL_VERSION, items = items.toList())

    private fun LauncherModel.item(id: String) = items.first { it.id == id }

    private fun rect(m: LauncherModel, id: String) = WorkspaceGeometry.itemRect(m.item(id), cols, rows)

    @Test
    fun aLargeIconTakesItsTwoByTwoCells() {
        val m = model(icon("big", 1, 2, span = 2))
        assertEquals(WorkspaceGeometry.CellRect(1f, 2f, 3f, 4f), rect(m, "big"))
        assertFalse(WorkspaceGeometry.isAreaFree(m, 0, WorkspaceGeometry.cellRect(2, 3, 1, 1), cols, rows))
        assertTrue(WorkspaceGeometry.isAreaFree(m, 0, WorkspaceGeometry.cellRect(3, 3, 1, 1), cols, rows))
    }

    @Test
    fun aLargeIconOnItsGridIsLeftAlone() {
        val m = model(icon("big", 3, 4, span = 2), icon("a", 0, 0))
        assertSame(m, WorkspaceGeometry.fitted(m, cols, rows))
    }

    @Test
    fun aLargeIconStaysLargeOnASmallerGrid() {
        // Columns 3-4 are past a 4-column grid: it moves in as a 2x2.
        val m = model(icon("big", 3, 0, span = 2))
        val fitted = WorkspaceGeometry.fitted(m, 4, rows).item("big")
        assertEquals(2, fitted.spanX)
        assertEquals(2 to 0, fitted.cellX to fitted.cellY)
        assertEquals(3f / 4, fitted.workspaceX!!, 0.0001f)
    }

    @Test
    fun aTileWiderThanASmallerGridIsCutToIt() {
        val m = model(icon("wide", 0, 1).copy(spanX = 5, workspaceX = 0.5f))
        val fitted = WorkspaceGeometry.fitted(m, 4, rows).item("wide")
        assertEquals(4 to 1, fitted.spanX to fitted.spanY)
        assertEquals(0.5f, fitted.workspaceX!!, 0.0001f)
    }

    private fun resized(m: LauncherModel, id: String, at: Pair<Int, Int>, span: Pair<Int, Int>) =
        LargeIcons.withCells(m, id, WorkspaceGeometry.cellRect(at.first, at.second, span.first, span.second), grid)

    private fun assertNoOverlaps(m: LauncherModel) = m.items.forEach {
        assertTrue(it.id, WorkspaceGeometry.isAreaFree(m, 0, rect(m, it.id), cols, rows, setOf(it.id)))
    }

    @Test
    fun anIconTakesAnyShape() {
        val m = model(icon("a", 1, 1))
        listOf(4 to 1, 1 to 3, 3 to 2, cols to rows).forEach { (spanX, spanY) ->
            val left = if (spanX == cols) 0 else 1
            val top = if (spanY == rows) 0 else 1
            val next = resized(m, "a", left to top, spanX to spanY)!!
            assertTrue(next.item("a").isLargeIcon)
            assertEquals(WorkspaceGeometry.cellRect(left, top, spanX, spanY), rect(next, "a"))
            assertSame(next, WorkspaceGeometry.fitted(next, cols, rows))
        }
    }

    @Test
    fun aTallNarrowIconIsLargeToo() {
        assertTrue(icon("a", 0, 0).copy(spanY = 3).isLargeIcon)
        assertFalse(icon("a", 0, 0).isLargeIcon)
    }

    @Test
    fun backToOneCellItIsAnIconAgain() {
        val next = resized(model(icon("a", 2, 3, span = 2)), "a", 3 to 4, 1 to 1)!!.item("a")
        assertFalse(next.isLargeIcon)
        assertEquals(3 to 4, next.cellX to next.cellY)
        assertEquals(3.5f / cols, next.workspaceX!!, 0.0001f)
    }

    @Test
    fun aResizeMovesTheNeighboursAside() {
        val m = model(icon("a", 0, 0), icon("b", 1, 0), icon("c", 0, 1), icon("d", 1, 1))
        val next = resized(m, "a", 0 to 0, 2 to 2)!!
        assertEquals(WorkspaceGeometry.cellRect(0, 0, 2, 2), rect(next, "a"))
        assertNoOverlaps(next)
    }

    @Test
    fun aFullPageRefusesAResize() {
        val items = (0 until rows).flatMap { y -> (0 until cols).map { x -> icon("i$x$y", x, y) } }
        val m = model(*items.toTypedArray())
        assertNull(resized(m, "i00", 0 to 0, 2 to 1))
        assertEquals(
            WorkspaceGeometry.ResizeRoom(0, 0, 0, 0),
            LargeIcons.room(m, m.item("i22"), rect(m, "i22"), grid)
        )
    }

    // A widget's edge would stop at b.
    @Test
    fun theRoomGoesPastNeighboursThatCanMove() {
        val m = model(icon("a", 1, 1), icon("b", 2, 1))
        assertEquals(WorkspaceGeometry.ResizeRoom(1, 1, 3, 4), LargeIcons.room(m, m.item("a"), rect(m, "a"), grid))
    }

    @Test
    fun aWidgetIsNotResizedAsAnIcon() =
        assertNull(resized(model(icon("w", 0, 0, type = ItemType.WIDGET)), "w", 0 to 0, 2 to 2))

    @Test
    fun theLargestSideIsTheShorterOne() {
        assertEquals(1, LargeIcons.largestSide(model(icon("a", 0, 0), icon("b", 0, 1).copy(spanX = 4))))
        assertEquals(3, LargeIcons.largestSide(model(icon("a", 0, 0, span = 3), icon("b", 3, 0).copy(spanY = 4))))
    }

    @Test
    fun anIconLeavingTheDesktopIsMadeSmall() {
        val m = model(icon("a", 0, 0, span = 2).copy(container = ContainerType.DOCK, rank = 1))
        val next = LargeIcons.withSmallIconsOffDesktop(m).item("a")
        assertEquals(1, next.spanX)
        assertEquals(1, next.spanY)
        // Widgets and desktop icons keep their spans.
        val kept = model(icon("b", 0, 0, span = 2))
        assertSame(kept, LargeIcons.withSmallIconsOffDesktop(kept))
    }

    @Test
    fun aFolderLeftWithOneAppKeepsItsSizeAndBackground() {
        val folder = icon("f", 1, 1, span = 2, type = ItemType.FOLDER).copy(tileBackground = true)
        val member = LauncherItem(
            id = "m", itemType = ItemType.APP, container = ContainerType.FOLDER, folderId = "f", label = "m"
        )
        val next = LauncherRepository.withSparseFolderDissolved(model(folder, member), "f").item("m")
        assertNotNull(next.workspaceX)
        assertTrue(next.isLargeIcon)
        assertTrue(next.tileBackground)
        assertEquals(1 to 1, next.cellX to next.cellY)
    }

    @Test
    fun aMovedIconIsPlacedAsATwoByTwo() {
        val m = model(icon("a", 0, 0, span = 2))
        val spots = PlacementSpots.page(m, m.item("a"), 0, cols, rows)
        assertTrue(PlacementSpots.Cell(0, 1, 0) in spots)
        assertFalse(PlacementSpots.Cell(0, cols - 1, 0) in spots)
    }
}
