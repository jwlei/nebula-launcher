package com.supernova.launcher.data

import com.supernova.launcher.modes.HomePlace
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.modes.LauncherModes
import com.supernova.launcher.modes.PieceRoom
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenLayouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// #215: a page goes with everything on it, and Undo puts it back as it was.
class PageRemovalTest {

    private fun item(
        id: String,
        page: Int,
        type: ItemType = ItemType.APP,
        container: ContainerType = ContainerType.WORKSPACE,
        folderId: String? = null
    ) = LauncherItem(
        id = id, itemType = type, container = container, page = page, folderId = folderId,
        packageName = "p.$id", className = "c.$id"
    )

    private val model = LauncherModel(
        items = listOf(
            item("a", 0),
            item("b", 1),
            item("f", 1, ItemType.FOLDER),
            item("m", 0, container = ContainerType.FOLDER, folderId = "f"),
            item("w", 1, ItemType.WIDGET),
            item("c", 2),
            item("d", 0, container = ContainerType.DOCK)
        ),
        pageCount = 3,
        defaultPage = 2
    )

    private fun LauncherModel.pageOf(id: String) = items.first { it.id == id }.page

    @Test
    fun thePageGoesWithItsItemsAndFolderMembers() {
        val (after, removed) = PageRemoval.removed(model, 1)!!
        assertEquals(2, after.pageCount)
        assertEquals(listOf("a", "c", "d"), after.items.map { it.id })
        assertEquals(1, after.pageOf("c"))
        assertEquals(1, after.defaultPage)
        assertEquals(setOf("b", "f", "m", "w"), removed.items.map { it.id }.toSet())
        assertEquals(listOf("w"), removed.widgets.map { it.id })
    }

    @Test
    fun undoPutsThePageBackAsItWas() {
        val (after, removed) = PageRemoval.removed(model, 1)!!
        val back = PageRemoval.restored(after, removed)
        assertEquals(model.pageCount, back.pageCount)
        assertEquals(model.defaultPage, back.defaultPage)
        assertEquals(model.items.sortedBy { it.id }, back.items.sortedBy { it.id })
    }

    private val withEmpty = model.copy(items = model.items.filterNot { it.id == "c" })

    @Test
    fun anEmptyPageGoesAndTheOnesAfterItMoveDown() {
        val emptied = model.copy(items = model.items.filterNot { it.page == 1 })
        val after = PageRemoval.withoutEmpty(emptied, 1, HomePlace.of(emptied))!!
        assertEquals(2, after.pageCount)
        assertEquals(1, after.pageOf("c"))
        assertEquals(1, after.defaultPage)
    }

    @Test
    fun aPageWithSomethingOnItOrNoneAtAllStays() {
        val home = HomePlace.of(withEmpty)
        assertNull(PageRemoval.withoutEmpty(withEmpty, 1, home))
        assertNull(PageRemoval.withoutEmpty(withEmpty, 3, home))
        assertNull(PageRemoval.withoutEmpty(LauncherModel(pageCount = 1), 0, home))
    }

    // A drag added page 3 to the upright home screen, and the phone turned with
    // the finger down: the one that shows has an empty page 3 of its own.
    @Test
    fun anEmptyPageOfTheHomeScreenTurnedToStays() {
        val upright = HomePlace.of(withEmpty)
        val sideways = turned(withEmpty, ScreenKind.LANDSCAPE)
        assertEquals(3, sideways.pageCount)
        assertNull(PageRemoval.withoutEmpty(sideways, 2, upright))
        assertEquals(2, PageRemoval.withoutEmpty(sideways, 2, HomePlace.of(sideways))!!.pageCount)
    }

    private fun turned(model: LauncherModel, screen: ScreenKind): LauncherModel {
        var made = 0
        return ScreenLayouts.switched(model, screen) { "$screen${made++}" }
    }

    // The page put back while `now` shows another home screen: that one stays
    // as it is, and the grid of the main screen has the page again.
    private fun assertBackOnTheMainGrid(now: LauncherModel, removed: RemovedPage) {
        val restored = PageRemoval.restored(now, removed)
        assertEquals(now.items, restored.items)
        assertEquals(now.pageCount, restored.pageCount)
        assertEquals(now.defaultPage, restored.defaultPage)
        val main = turned(restored, ScreenKind.MAIN)
        val grid = LauncherModes.switched(main, LauncherMode.GRID, PieceRoom(cols = 5, rows = 6))
        assertEquals(model.pageCount, grid.pageCount)
        assertEquals(model.defaultPage, grid.defaultPage)
        assertEquals(model.items.sortedBy { it.id }, grid.items.sortedBy { it.id })
    }

    @Test
    fun undoAfterTurningOrFoldingPutsThePageBackOnItsOwnScreen() {
        val (after, removed) = PageRemoval.removed(model, 1)!!
        assertBackOnTheMainGrid(turned(after, ScreenKind.LANDSCAPE), removed)
        assertBackOnTheMainGrid(turned(after, ScreenKind.WIDE), removed)
    }

    @Test
    fun undoInAnotherStylePutsThePageBackOnTheGrid() {
        val (after, removed) = PageRemoval.removed(model, 1)!!
        val listed = LauncherModes.switched(after, LauncherMode.LIST, PieceRoom(cols = 5, rows = 6))
        assertBackOnTheMainGrid(listed, removed)
        assertBackOnTheMainGrid(turned(listed, ScreenKind.LANDSCAPE), removed)
    }

    @Test
    fun theHomePageComesBackAsHome() {
        val (after, removed) = PageRemoval.removed(model, 2)!!
        assertEquals(1, after.defaultPage)
        val back = PageRemoval.restored(after, removed)
        assertEquals(2, back.defaultPage)
        assertEquals(2, back.pageOf("c"))
    }

    @Test
    fun theOnlyPageStays() {
        assertNull(PageRemoval.removed(LauncherModel(items = listOf(item("a", 0)), pageCount = 1), 0))
        assertNull(PageRemoval.removed(model, 5))
    }

    @Test
    fun itemsBackAlreadyAreNotDoubled() {
        val (after, removed) = PageRemoval.removed(model, 0)!!
        val withA = after.copy(items = after.items + item("a", 0))
        val back = PageRemoval.restored(withA, removed)
        assertEquals(1, back.items.count { it.id == "a" })
        assertEquals(3, back.pageCount)
    }
}
