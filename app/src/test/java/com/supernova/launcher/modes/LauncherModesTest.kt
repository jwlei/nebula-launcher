package com.supernova.launcher.modes

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.WorkspaceGeometry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LauncherModesTest {

    private val grid = LauncherModel(
        items = listOf(
            LauncherItem("maps", ItemType.APP, packageName = "com.maps", className = "Main"),
            LauncherItem("clock", ItemType.WIDGET, cellY = 1, spanX = 2, appWidgetId = 7, widgetProvider = "com.c/W")
        ),
        pageCount = 3, defaultPage = 1
    )

    private fun to(model: LauncherModel, mode: LauncherMode, rows: Int = ROWS) =
        LauncherModes.switched(model, mode, PieceRoom(COLS, rows))

    private fun rect(model: LauncherModel, piece: HomePiece, rows: Int = ROWS) =
        WorkspaceGeometry.itemRect(model.items.single { it.homePiece == piece }, COLS, rows)

    // The list's dock starts as the grid's, as items of its own, and is not
    // filled over what is in it.
    @Test
    fun theListsDockStartsAsTheGrids() {
        val docked = grid.copy(
            items = grid.items + listOf(
                LauncherItem("mail", ItemType.APP, ContainerType.DOCK, packageName = "com.mail"),
                LauncherItem("photos", ItemType.FOLDER, ContainerType.DOCK, rank = 1, label = "Photos"),
                LauncherItem("camera", ItemType.APP, ContainerType.FOLDER, folderId = "photos")
            )
        )
        var made = 0
        val ids = { "new${made++}" }
        fun dockOf(model: LauncherModel) = model.items.filter { it.container == ContainerType.DOCK }

        val there = ListDock.filled(to(docked, LauncherMode.LIST), ids)
        assertEquals(listOf("new0", "new1"), dockOf(there).map { it.id })
        assertEquals("new1", there.items.single { it.container == ContainerType.FOLDER }.folderId)
        assertEquals(there, ListDock.filled(there, ids))
        assertEquals(docked.items, to(there, LauncherMode.GRID).items)

        // While the grid shows, the list's stored home screen gets it.
        val stored = ListDock.filled(to(to(docked, LauncherMode.LIST), LauncherMode.GRID), ids)
        assertEquals(2, dockOf(to(stored, LauncherMode.LIST)).size)
        assertEquals(docked.items, stored.items)
        // And a list laid out for the first time, with the dock on.
        val first = LauncherModes.switched(docked, LauncherMode.LIST, PieceRoom(COLS, ROWS, dock = true, newId = ids))
        assertEquals(2, dockOf(first).size)
    }

    @Test
    fun theGridComesBackAsItWas() {
        val there = to(grid, LauncherMode.LIST)
        assertEquals(LauncherMode.LIST, LauncherModes.modeOf(there))
        assertEquals(grid.items, LauncherModes.grid(there).items)
        val back = to(there, LauncherMode.GRID)
        assertEquals(grid, back.copy(layouts = emptyMap()))
    }

    @Test
    fun aModeKeepsItsWidgetsAndSizes() {
        val list = to(grid, LauncherMode.LIST)
        val widget = LauncherItem("w", ItemType.WIDGET, appWidgetId = 9, widgetProvider = "com.w/W")
        val edited = list.copy(items = list.items.map { it.copy(spanY = 2) } + widget)
        val again = to(to(edited, LauncherMode.INDEX), LauncherMode.LIST)
        assertEquals(edited.items, again.items)
    }

    @Test
    fun theIndexHasTheLowerHalf() {
        val even = rect(to(grid, LauncherMode.INDEX), HomePiece.INDEX)
        assertEquals(WorkspaceGeometry.CellRect(0f, 3f, 5f, 6f), even)
        val odd = rect(to(grid, LauncherMode.INDEX, rows = 7), HomePiece.INDEX, rows = 7)
        assertEquals(WorkspaceGeometry.CellRect(0f, 3.5f, 5f, 7f), odd)
    }

    // One frame, the lower two thirds, with room for widgets on top.
    @Test
    fun theListLauncherLeavesRoomOnTop() {
        val list = to(grid, LauncherMode.LIST)
        assertEquals(listOf(HomePiece.LIST), list.items.map { it.homePiece })
        assertTrue(WorkspaceGeometry.isAreaFree(list, 0, WorkspaceGeometry.CellRect(0f, 0f, 5f, 2f), COLS, ROWS))
        assertEquals(WorkspaceGeometry.CellRect(0f, 2f, 5f, 6f), rect(list, HomePiece.LIST))
    }

    @Test
    fun aPieceTakenOffComesBack() {
        val list = to(grid, LauncherMode.LIST)
        val without = list.copy(items = list.items.filterNot { it.homePiece == HomePiece.LIST })
        assertEquals(list, LauncherModes.withPieces(without, PieceRoom(COLS, ROWS)))
        assertEquals(list, LauncherModes.withPieces(list, PieceRoom(COLS, ROWS)))
        assertEquals(grid, LauncherModes.withPieces(grid, PieceRoom(COLS, ROWS)))
    }

    // Settings has no row for it: picking the style is the way back.
    @Test
    fun pickingAStyleAgainPutsItsPieceBack() {
        val room = PieceRoom(COLS, ROWS)
        val list = to(grid, LauncherMode.LIST)
        val without = list.copy(items = list.items.filterNot { it.homePiece == HomePiece.LIST })

        assertEquals(list, LauncherModes.switched(without, LauncherMode.LIST, room))
        val back = LauncherModes.switched(to(without, LauncherMode.GRID), LauncherMode.LIST, room)
        assertEquals(listOf(HomePiece.LIST), back.items.map { it.homePiece })
    }

    @Test
    fun editsReachTheHomeScreensThatDoNotShow() {
        val list = to(grid, LauncherMode.LIST)
        val bare = LauncherModes.onEvery(list) { model ->
            model.copy(items = model.items.filterNot { it.packageName == "com.maps" })
        }
        assertEquals(listOf("clock"), LauncherModes.grid(bare).items.map { it.id })
        assertEquals(list.items, bare.items)
        val added = LauncherModes.onGrid(list) { it.copy(items = it.items + LauncherItem("new", ItemType.APP)) }
        assertEquals(list.items, added.items)
        assertEquals("new", LauncherModes.grid(added).items.last().id)
        assertTrue(7 in LauncherModes.itemsOf(list).map { it.appWidgetId })
    }

    @Test
    fun onlyAModesOwnPiecesAreRead() {
        assertNull(grid.items.last().homePiece)
        assertNull(HomePiece.of("nebula.piece/LATER"))
    }

    private companion object {
        const val COLS = 5
        const val ROWS = 6
    }
}
