package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// A drop on an occupied dock slot trades the two items' places, whatever the
// dropped one came from, and never parks the displaced icon at a page cell
// left over from long ago.
class DockSwapTest {

    private fun app(id: String, container: ContainerType, page: Int = 0, x: Int = 0, y: Int = 0, rank: Int = 0, folder: String? = null) =
        LauncherItem(
            id = id, itemType = ItemType.APP, container = container, page = page, cellX = x, cellY = y,
            rank = rank, folderId = folder, packageName = "p.$id", className = "c.$id"
        )

    private fun LauncherModel.item(id: String) = items.first { it.id == id }

    @Test
    fun dockToDockTradesSlots() {
        // A dock icon keeps whatever page and cell it had before it was
        // docked; they must not be where the displaced icon goes.
        val model = LauncherModel(
            items = listOf(
                app("a", ContainerType.DOCK, page = 3, x = 2, y = 2, rank = 0),
                app("b", ContainerType.DOCK, rank = 1)
            ),
            pageCount = 1
        )
        val moved = LauncherRepository.movedToDock(model, "a", 1)
        assertEquals(ContainerType.DOCK, moved.item("a").container)
        assertEquals(1, moved.item("a").rank)
        assertEquals(ContainerType.DOCK, moved.item("b").container)
        assertEquals(0, moved.item("b").rank)
    }

    @Test
    fun pageToDockSendsTheDisplacedIconToTheFreedCell() {
        val model = LauncherModel(
            items = listOf(app("w", ContainerType.WORKSPACE, page = 1, x = 2, y = 3), app("d", ContainerType.DOCK, rank = 0)),
            pageCount = 2
        )
        val moved = LauncherRepository.movedToDock(model, "w", 0)
        assertEquals(ContainerType.DOCK, moved.item("w").container)
        val displaced = moved.item("d")
        assertEquals(ContainerType.WORKSPACE, displaced.container)
        assertEquals(1, displaced.page)
        assertEquals(2, displaced.cellX)
        assertEquals(3, displaced.cellY)
    }

    // A Large icon's own spot is the middle of its 2x2; the dock icon that
    // takes its place sits on a cell, not where the four meet.
    @Test
    fun aLargeIconsPlaceIsTakenOnACell() {
        val large = app("L", ContainerType.WORKSPACE, x = 1, y = 1)
            .copy(spanX = 2, spanY = 2, workspaceX = 0.5f, workspaceY = 0.5f)
        val model = LauncherModel(items = listOf(large, app("d", ContainerType.DOCK, rank = 0)), pageCount = 1)
        val displaced = LauncherRepository.movedToDock(model, "L", 0).item("d")
        assertEquals(ContainerType.WORKSPACE, displaced.container)
        assertEquals(1, displaced.cellX)
        assertNull(displaced.workspaceX)
        assertNull(displaced.workspaceY)
    }

    // On half cells it is the whole cell in its middle, not the one it only
    // half covers, where a neighbour may reach in.
    @Test
    fun aLargeIconsPlaceOnHalfCellsIsTakenOnAWholeCellItHeld() {
        val grid = LargeIcons.Grid(5, 5, halfCells = true)
        val large = app("L", ContainerType.WORKSPACE).copy(spanX = 2, spanY = 2)
        val rect = LargeIcons.dropRect(large, 2.5f, 1.5f, grid)
        val (x, y) = LargeIcons.cellOf(rect)
        val placed = large.copy(cellX = x, cellY = y, workspaceX = 2.5f / 5, workspaceY = 1.5f / 5)
        val neighbour = app("n", ContainerType.WORKSPACE).copy(workspaceX = 1f / 5, workspaceY = 1f / 5)
        val docked = app("d", ContainerType.DOCK, rank = 0)
        val model = LauncherModel(items = listOf(placed, neighbour, docked), pageCount = 1)
        val moved = LauncherRepository.movedToDock(model, "L", 0)
        assertEquals(2 to 1, moved.item("d").let { it.cellX to it.cellY })
        val spot = WorkspaceGeometry.itemRect(moved.item("d"), 5, 5)
        assertTrue(WorkspaceGeometry.isAreaFree(moved, 0, spot, 5, 5, setOf("d")))
    }

    @Test
    fun folderToDockPutsTheDisplacedIconInTheFolder() {
        val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER, page = 0, cellX = 1, cellY = 1, label = "F")
        val model = LauncherModel(
            items = listOf(
                folder,
                app("m", ContainerType.FOLDER, rank = 2, folder = "f"),
                app("d", ContainerType.DOCK, rank = 0)
            )
        )
        val moved = LauncherRepository.movedToDock(model, "m", 0)
        assertEquals(ContainerType.DOCK, moved.item("m").container)
        assertNull(moved.item("m").folderId)
        val displaced = moved.item("d")
        assertEquals(ContainerType.FOLDER, displaced.container)
        assertEquals("f", displaced.folderId)
        assertEquals(2, displaced.rank)
    }

    // Folders go inside folders (#369): the docked one trades into the
    // folder the app came out of.
    @Test
    fun aDockedFolderTradesIntoTheFolderTheAppLeft() {
        val model = LauncherModel(
            items = listOf(
                LauncherItem(id = "f", itemType = ItemType.FOLDER, label = "F"),
                app("m", ContainerType.FOLDER, rank = 0, folder = "f"),
                LauncherItem(id = "g", itemType = ItemType.FOLDER, container = ContainerType.DOCK, rank = 0, label = "G")
            )
        )
        val moved = LauncherRepository.movedToDock(model, "m", 0)
        assertEquals(ContainerType.DOCK, moved.item("m").container)
        assertEquals(ContainerType.FOLDER, moved.item("g").container)
        assertEquals("f", moved.item("g").folderId)
    }

    @Test
    fun anEmptySlotMovesOnlyTheDroppedItem() {
        val model = LauncherModel(
            items = listOf(app("w", ContainerType.WORKSPACE, x = 1), app("d", ContainerType.DOCK, rank = 0))
        )
        val moved = LauncherRepository.movedToDock(model, "w", 3)
        assertEquals(3, moved.item("w").rank)
        assertEquals(model.item("d"), moved.item("d"))
    }

    @Test
    fun widgetsStayOffTheDock() {
        val model = LauncherModel(
            items = listOf(LauncherItem(id = "x", itemType = ItemType.WIDGET, appWidgetId = 5, spanX = 2, spanY = 2))
        )
        assertSame(model, LauncherRepository.movedToDock(model, "x", 0))
    }
}
