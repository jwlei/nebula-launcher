package com.supernova.launcher.modes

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
        LauncherModes.switched(model, mode, COLS, rows)

    private fun rect(model: LauncherModel, piece: HomePiece, rows: Int = ROWS) =
        WorkspaceGeometry.itemRect(model.items.single { it.homePiece == piece }, COLS, rows)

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

    @Test
    fun theListsPiecesLeaveRoomOnTopAndDoNotOverlap() {
        val list = to(grid, LauncherMode.LIST)
        assertEquals(HomePiece.entries.filter { it.mode == LauncherMode.LIST }, list.items.map { it.homePiece })
        assertTrue(WorkspaceGeometry.isAreaFree(list, 0, WorkspaceGeometry.CellRect(0f, 0f, 5f, 2f), COLS, ROWS))
        assertEquals(WorkspaceGeometry.CellRect(0f, 2f, 4f, 6f), rect(list, HomePiece.LIST))
        assertEquals(WorkspaceGeometry.CellRect(4f, 2f, 5f, 5f), rect(list, HomePiece.LETTERS))
        assertEquals(WorkspaceGeometry.CellRect(4f, 5f, 5f, 6f), rect(list, HomePiece.SEARCH))
    }

    @Test
    fun aPieceTakenOffComesBack() {
        val list = to(grid, LauncherMode.LIST)
        val without = list.copy(items = list.items.filterNot { it.homePiece == HomePiece.SEARCH })
        assertEquals(list, LauncherModes.withPieces(without, COLS, ROWS) { "" })
        assertEquals(list, LauncherModes.withPieces(list, COLS, ROWS) { "" })
        assertEquals(grid, LauncherModes.withPieces(grid, COLS, ROWS) { "" })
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
