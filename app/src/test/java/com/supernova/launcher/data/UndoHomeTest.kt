package com.supernova.launcher.data

import com.supernova.launcher.modes.HomePlace
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.LauncherModes
import com.supernova.launcher.modes.PieceRoom
import com.supernova.launcher.modes.ScreenGrid
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenLayouts
import com.supernova.launcher.modes.ScreenSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

// Undo of a removed or moved item once the phone was turned, or the launcher
// style changed: it goes back to the home screen it was taken from, on that
// one's own grid and dock, and the one that shows stays as it is.
class UndoHomeTest {

    private val room = PieceRoom(cols = 5, rows = 6)

    // 5 x 6 with a dock of 5, and 8 x 4 with a dock of 7 held sideways.
    private val prefs = ScreenSettings.edited(LauncherPrefs(gridCols = 5, gridRows = 6, dockCount = 5)) {
        copy(landscape = true).withGrid(ScreenKind.LANDSCAPE, ScreenGrid(cols = 8, rows = 4, dock = 7))
    }

    private fun app(id: String, cellX: Int = 0, cellY: Int = 0) = LauncherItem(
        id = id, itemType = ItemType.APP, cellX = cellX, cellY = cellY, packageName = "p.$id", className = "c.$id"
    )

    private fun docked(id: String, rank: Int) = app(id).copy(container = ContainerType.DOCK, rank = rank)

    private fun member(id: String, rank: Int) =
        app(id).copy(container = ContainerType.FOLDER, folderId = "f", rank = rank)

    private val main = LauncherModel(
        items = listOf(
            app("a", 4, 5),
            app("b", 0, 0),
            LauncherItem(id = "f", itemType = ItemType.FOLDER, page = 1, cellX = 2, cellY = 3, label = "Games"),
            member("m1", 0),
            member("m2", 1),
            docked("d", 0)
        ),
        pageCount = 2
    )

    private fun turned(model: LauncherModel, screen: ScreenKind): LauncherModel {
        var made = 0
        return ScreenLayouts.switched(model, screen) { "$screen${made++}" }
    }

    private fun sideways(vararg items: LauncherItem) =
        turned(main, ScreenKind.LANDSCAPE).copy(items = items.toList())

    private fun undoOn(model: LauncherModel) = UndoHome.of(prefs, HomePlace.of(model))

    private fun LauncherModel.byId() = items.associateBy { it.id }

    // What shows in `now` is as it was, and the main screen's grid is whole.
    private fun assertBackOnMain(now: LauncherModel, undone: LauncherModel) {
        assertEquals(now.items, undone.items)
        val grid = LauncherModes.switched(turned(undone, ScreenKind.MAIN), LauncherMode.GRID, room)
        assertEquals(main.byId(), grid.byId())
    }

    @Test
    fun onTheSameHomeScreenItGoesBackWhereItWas() {
        val after = ItemRemoval.removed(main, "a")
        val undone = undoOn(main).restored(after, ItemRemoval.taken(main, "a"))
        assertEquals(main.byId(), undone.byId())
    }

    @Test
    fun turnedSinceItGoesBackToTheScreenItLeft() {
        val now = turned(ItemRemoval.removed(main, "a"), ScreenKind.LANDSCAPE)
        assertBackOnMain(now, undoOn(main).restored(now, ItemRemoval.taken(main, "a")))
    }

    @Test
    fun inAnotherStyleItGoesBackToTheGrid() {
        // One of the folder's two apps, which took the folder with it.
        val taken = ItemRemoval.taken(main, "m1")
        val listed = LauncherModes.switched(ItemRemoval.removed(main, "m1"), LauncherMode.LIST, room)
        assertBackOnMain(listed, undoOn(main).replaced(listed, taken))
        val both = turned(listed, ScreenKind.LANDSCAPE)
        assertBackOnMain(both, undoOn(main).replaced(both, taken))
    }

    @Test
    fun aScreenThatWaitsKeepsItsOwnGrid() {
        // Both past the main screen's five columns.
        val before = sideways(app("x", 7, 3), app("y", 6, 3))
        val now = turned(ItemRemoval.removed(before, "x"), ScreenKind.MAIN)
        val undone = undoOn(before).restored(now, ItemRemoval.taken(before, "x"))
        assertEquals(now.items, undone.items)
        assertEquals(before.byId(), turned(undone, ScreenKind.LANDSCAPE).byId())
    }

    @Test
    fun aScreenThatWaitsKeepsItsOwnDock() {
        val before = sideways(*Array(6) { docked("d$it", it) })
        val left = ItemRemoval.removed(before, "d2")
        // Its slot is taken by now, and the only free one is the seventh.
        val now = turned(left.copy(items = left.items + docked("new", 2)), ScreenKind.MAIN)
        val undone = undoOn(before).restored(now, ItemRemoval.taken(before, "d2"))
        val back = turned(undone, ScreenKind.LANDSCAPE).byId().getValue("d2")
        assertEquals(ContainerType.DOCK to 6, back.container to back.rank)
    }

    @Test
    fun withItsHomeScreenGoneNothingChanges() {
        val before = sideways(app("x", 7, 3))
        val now = turned(ItemRemoval.removed(before, "x"), ScreenKind.MAIN)
        val without = ScreenLayouts.startedAgain(now, ScreenKind.LANDSCAPE) { "new" }
        assertSame(without, undoOn(before).restored(without, before.items))
        val noList = UndoHome.of(prefs, HomePlace(ScreenKind.MAIN, LauncherMode.LIST))
        assertEquals(main, noList.restored(main, before.items))
    }

    @Test
    fun withNothingToPutBackNoSpotIsRewritten() {
        // "far" is off the grid: shown on another cell, its own one kept.
        val held = main.copy(items = main.items + app("far", 7, 0))
        val now = turned(held, ScreenKind.LANDSCAPE)
        assertEquals(now, undoOn(held).restored(now, listOf(app("a", 4, 5))))
        assertEquals(held, undoOn(held).restored(held, listOf(app("a", 4, 5))))
    }

    @Test
    fun selectAppsIsUndoneWhereItWasMade() {
        val added = LaunchableApp("p.new", "c.new", "New", 0L) to "n"
        val after = FolderChecklist.applied(main, "f", listOf(added), setOf("m1"))
        val change = ItemChange.between(main, after)
        val now = turned(after, ScreenKind.LANDSCAPE)
        assertBackOnMain(now, UndoHome.of(prefs, change.home).undone(now, change))
    }

    @Test
    fun aSortedFolderGetsItsOrderBackWhereItWasSorted() {
        val sorted = FolderSort.reordered(main, "f", listOf("m2", "m1"))
        val order = listOf("m1", "m2")
        assertEquals(main, undoOn(main).reordered(sorted, "f", order))
        val now = turned(sorted, ScreenKind.LANDSCAPE)
        assertBackOnMain(now, undoOn(main).reordered(now, "f", order))
        val listed = LauncherModes.switched(sorted, LauncherMode.LIST, room)
        assertBackOnMain(listed, undoOn(main).reordered(listed, "f", order))
    }

    @Test
    fun aFolderMovedToTheDrawerComesBackWhereItWas() {
        val moved = FolderToDrawer.moved(main, "f", DrawerTarget.MainList, "Folder") { "g" }!!
        val now = turned(moved.home, ScreenKind.LANDSCAPE)
        assertBackOnMain(now, UndoHome.of(prefs, moved.move.home).replaced(now, moved.move.items))
    }
}
