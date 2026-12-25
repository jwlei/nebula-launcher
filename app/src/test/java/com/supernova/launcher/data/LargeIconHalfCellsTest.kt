package com.supernova.launcher.data

import com.supernova.launcher.data.WorkspaceGeometry.CellRect
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// A Large icon with Subgrid positioning on (#759): it stands on half cells,
// and what is in its way there makes room as for any icon.
class LargeIconHalfCellsTest {

    private val cols = 5
    private val rows = 6
    private val whole = LargeIcons.Grid(cols, rows)
    private val halves = LargeIcons.Grid(cols, rows, halfCells = true)

    // By its top-left corner in cells, half ones included.
    private fun icon(id: String, left: Float, top: Float, span: Int = 1): LauncherItem {
        val rect = CellRect(left, top, left + span, top + span)
        val (cellX, cellY) = LargeIcons.cellOf(rect)
        return LauncherItem(
            id = id, itemType = ItemType.APP, label = id, cellX = cellX, cellY = cellY, spanX = span, spanY = span,
            workspaceX = (left + span / 2f) / cols, workspaceY = (top + span / 2f) / rows
        )
    }

    private fun widget(id: String, x: Int, y: Int, spanX: Int, spanY: Int) =
        LauncherItem(id = id, itemType = ItemType.WIDGET, cellX = x, cellY = y, spanX = spanX, spanY = spanY)

    private fun model(vararg items: LauncherItem) =
        LauncherModel(version = CURRENT_MODEL_VERSION, items = items.toList())

    private fun LauncherModel.item(id: String) = items.first { it.id == id }

    private fun rect(m: LauncherModel, id: String) = WorkspaceGeometry.itemRect(m.item(id), cols, rows)

    private fun assertRect(left: Float, top: Float, span: Int, actual: CellRect) {
        assertEquals(left, actual.left, 0.001f)
        assertEquals(top, actual.top, 0.001f)
        assertEquals(left + span, actual.right, 0.001f)
        assertEquals(top + span, actual.bottom, 0.001f)
    }

    private fun dropRect(centreX: Float, centreY: Float, grid: LargeIcons.Grid) =
        LargeIcons.dropRect(icon("big", 0f, 0f, span = 2), centreX, centreY, grid)

    // A drop of `id` with its middle there, as WorkspaceDrops and the
    // repository make it: the neighbours aside, then the icon on its rect.
    private fun dropped(m: LauncherModel, id: String, centreX: Float, centreY: Float): LauncherModel? {
        val target = LargeIcons.dropRect(m.item(id), centreX, centreY, halves)
        val aside = WorkspaceGeometry.solveReorder(m, 0, target, cols, rows, setOf(id))
            ?.let { moves -> LauncherRepository.applyDisplacement(m, moves, id, cols, rows) }
        return aside?.copy(items = aside.items.map { if (it.id == id) icon(id, target.left, target.top, 2) else it })
    }

    private fun assertNoOverlaps(m: LauncherModel) = m.items.forEach {
        assertTrue(it.id, WorkspaceGeometry.isAreaFree(m, 0, rect(m, it.id), cols, rows, setOf(it.id)))
    }

    @Before
    fun strictPlacement() {
        WorkspaceGeometry.allowWidgetOverlap = false
        WorkspaceGeometry.allowPlacementOverlap = false
    }

    @Test
    fun `a drop snaps to the nearest half cell, each way by itself`() {
        assertEquals(CellRect(1.5f, 2f, 3.5f, 4f), dropRect(2.4f, 3.1f, halves))
        assertEquals(CellRect(1f, 2.5f, 3f, 4.5f), dropRect(2.2f, 3.7f, halves))
    }

    @Test
    fun `without the subgrid a drop snaps to whole cells`() {
        assertEquals(CellRect(1f, 2f, 3f, 4f), dropRect(2.4f, 3.1f, whole))
        assertEquals(CellRect(2f, 3f, 4f, 5f), dropRect(2.5f, 3.7f, whole))
    }

    @Test
    fun `a drop past the grid's edge stays inside it`() {
        listOf(whole, halves).forEach { grid ->
            assertEquals(CellRect(0f, 0f, 2f, 2f), dropRect(-0.4f, 0.2f, grid))
            assertEquals(CellRect(3f, 4f, 5f, 6f), dropRect(5.3f, 6f, grid))
        }
        // The last half cell before the edge is a place of its own.
        assertEquals(CellRect(2.5f, 0.5f, 4.5f, 2.5f), dropRect(3.6f, 1.4f, halves))
    }

    @Test
    fun `its cell is the first whole one it holds`() {
        assertEquals(1 to 2, LargeIcons.cellOf(CellRect(1f, 2f, 3f, 4f)))
        assertEquals(2 to 3, LargeIcons.cellOf(CellRect(1.5f, 2.5f, 3.5f, 4.5f)))
        assertEquals(3 to 4, LargeIcons.cellOf(CellRect(2.5f, 3.5f, 4.5f, 5.5f)))
        // A spot read back from a part of the page is a hair off.
        assertEquals(1 to 2, LargeIcons.cellOf(CellRect(1.001f, 1.499f, 3.001f, 3.499f)))
    }

    // Subgrid turned off changes no stored spot, for an icon of either size.
    @Test
    fun `on any half cell of the grid it is left where it is`() {
        for (x in 0..(cols - 2) * 2) {
            for (y in 0..(rows - 2) * 2) {
                val m = model(icon("big", x / 2f, y / 2f, span = 2))
                assertSame("$x,$y", m, WorkspaceGeometry.fitted(m, cols, rows))
            }
        }
    }

    @Test
    fun `it covers every cell it touches`() {
        val m = model(icon("big", 1.5f, 1.5f, span = 2))
        fun free(x: Int, y: Int) =
            WorkspaceGeometry.isAreaFree(m, 0, WorkspaceGeometry.cellRect(x, y, 1, 1), cols, rows)
        for (x in 1..3) for (y in 1..3) assertFalse("$x,$y", free(x, y))
        assertTrue(free(0, 1))
        assertTrue(free(4, 1))
        assertTrue(free(1, 0))
        assertTrue(free(1, 4))
        // What is added next goes round it.
        assertEquals(0 to 4, WorkspaceGeometry.findFreeCell(m, 0, 3, 2, cols, rows))
    }

    @Test
    fun `an icon on a whole cell it only half covers moves aside by a whole cell`() {
        val next = dropped(model(icon("big", 3f, 4f, span = 2), icon("a", 1f, 1f)), "big", 2.5f, 2f)!!
        assertRect(1.5f, 1f, 2, rect(next, "big"))
        assertRect(0f, 1f, 1, rect(next, "a"))
        assertNoOverlaps(next)
    }

    @Test
    fun `an icon on half cells beside it stays, one under it keeps its half`() {
        val beside = model(icon("big", 3f, 4f, span = 2), icon("a", 0.5f, 1.5f))
        assertRect(0.5f, 1.5f, 1, rect(dropped(beside, "big", 2.5f, 2.5f)!!, "a"))

        val under = model(icon("big", 3f, 4f, span = 2), icon("a", 3f, 1.5f))
        val next = dropped(under, "big", 2.5f, 2.5f)!!
        assertRect(4f, 1.5f, 1, rect(next, "a"))
        assertNoOverlaps(next)
    }

    @Test
    fun `a widget it reaches into moves aside whole`() {
        val m = model(icon("big", 3f, 4f, span = 2), widget("w", 0, 0, 2, 2))
        val next = dropped(m, "big", 2.5f, 2.5f)!!
        assertRect(1.5f, 1.5f, 2, rect(next, "big"))
        assertNoOverlaps(next)

        // As wide as the page and with a row to spare, it can't clear the icon.
        val wide = model(icon("big", 0f, 4f, span = 2), widget("w", 0, 0, cols, 5))
        assertNull(dropped(wide, "big", 2.5f, 2.5f))
    }

    @Test
    fun `on half cells it is pushed aside by whole cells and keeps its half`() {
        val m = model(icon("big", 1.5f, 1.5f, span = 2))
        val target = WorkspaceGeometry.cellRect(1, 2, 1, 1)
        val moves = WorkspaceGeometry.solveReorder(m, 0, target, cols, rows, emptySet())!!
        val next = LauncherRepository.applyDisplacement(m, moves, null, cols, rows)!!
        assertRect(2.5f, 1.5f, 2, rect(next, "big"))
        assertEquals(LargeIcons.cellOf(rect(next, "big")), next.item("big").let { it.cellX to it.cellY })
        assertSame(next, WorkspaceGeometry.fitted(next, cols, rows))
    }

    @Test
    fun `made large between two cells an icon grows over both, its middle staying`() {
        val m = model(icon("a", 1.5f, 2.5f))
        val next = LargeIcons.withIconSize(m, "a", large = true, halves)!!
        assertRect(1f, 2f, 2, rect(next, "a"))
        assertEquals(m.item("a").workspaceX!!, next.item("a").workspaceX!!, 0.0001f)
        assertEquals(m.item("a").workspaceY!!, next.item("a").workspaceY!!, 0.0001f)
    }

    // Between two columns but on a row: over both columns, and from its row
    // as an icon on whole cells.
    @Test
    fun `each way goes by where the icon stands that way`() {
        val m = model(icon("a", 1.5f, 2f))
        assertRect(1f, 2f, 2, rect(LargeIcons.withIconSize(m, "a", large = true, halves)!!, "a"))
        val blocked = model(icon("a", 1.5f, 2f), icon("b", 1f, 3f))
        assertRect(1f, 1f, 2, rect(LargeIcons.withIconSize(blocked, "a", large = true, halves)!!, "a"))
    }

    @Test
    fun `made large with its cells taken it pushes the neighbours aside`() {
        val m = model(icon("a", 1.5f, 2.5f), icon("b", 2.5f, 2.5f), icon("c", 0.5f, 2.5f))
        val next = LargeIcons.withIconSize(m, "a", large = true, halves)!!
        assertRect(1f, 2f, 2, rect(next, "a"))
        assertNoOverlaps(next)
    }

    @Test
    fun `an icon on whole cells is made large the same with the subgrid`() {
        val m = model(icon("a", 1f, 1f), icon("b", 2f, 1f), icon("c", 4f, 5f))
        listOf("a", "c").forEach { id ->
            assertEquals(
                LargeIcons.withIconSize(m, id, large = true, whole),
                LargeIcons.withIconSize(m, id, large = true, halves)
            )
        }
    }

    // One left between cells by a subgrid since turned off grows from its
    // stored cell, as it did.
    @Test
    fun `without the subgrid an icon is made large from its cell`() {
        val m = model(icon("a", 1.5f, 2.5f))
        assertRect(2f, 3f, 2, rect(LargeIcons.withIconSize(m, "a", large = true, whole)!!, "a"))
    }

    @Test
    fun `made normal on half cells it stands on the cell in its middle`() {
        listOf(whole, halves).forEach { grid ->
            val m = model(icon("a", 1.5f, 2.5f, span = 2), icon("b", 0.5f, 2.5f))
            val next = LargeIcons.withIconSize(m, "a", large = false, grid)!!
            assertRect(2f, 3f, 1, rect(next, "a"))
            assertEquals(m.item("a").workspaceX!!, next.item("a").workspaceX!!, 0.0001f)
            assertNoOverlaps(next)
        }
    }

    @Test
    fun `a screen reader's cell is where it lands, on both grids`() {
        val big = icon("big", 0f, 0f, span = 2)
        val m = model(big)
        PlacementSpots.page(m, big, 0, cols, rows).filterIsInstance<PlacementSpots.Cell>().forEach { spot ->
            val (x, y) = spot.aimOf(big)
            val cells = WorkspaceGeometry.cellRect(spot.cellX, spot.cellY, 2, 2)
            assertEquals(cells, LargeIcons.dropRect(big, x, y, whole))
            assertEquals(cells, LargeIcons.dropRect(big, x, y, halves))
        }
        assertEquals(1.5f to 2.5f, PlacementSpots.Cell(0, 1, 2).aimOf(icon("a", 0f, 0f)))
    }

    @Test
    fun `a backup brings it back where it was`() {
        val m = model(icon("big", 1.5f, 2.5f, span = 2), icon("a", 0.5f, 0.5f))
        val back = ModelMigrations.migrate(Json.decodeFromString<LauncherModel>(Json.encodeToString(m)))
        assertEquals(m.items, back.items)
        assertEquals(m.items, WorkspaceGeometry.fitted(back, cols, rows).items)
    }
}
