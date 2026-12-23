package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The Undo of an app leaving a folder another way than Remove: Select apps,
// which can add others in the same go, and Move to Home.
class ItemChangeTest {

    private val folder = LauncherItem(
        id = "f", itemType = ItemType.FOLDER, page = 1, cellX = 2, cellY = 3, label = "Games",
        folderLook = FolderLook(columns = 3)
    )

    private fun app(id: String, rank: Int) = LauncherItem(
        id = id, itemType = ItemType.APP, container = ContainerType.FOLDER, folderId = "f", rank = rank,
        label = id, packageName = "p.$id", className = "c.$id"
    )

    private val renamed = app("a", 0).copy(
        appEdit = AppOverride(customLabel = "Mine", iconPackPackage = "pack", iconDrawableName = "icon"),
        swipeAction = "p.x/c.x", swipeLabel = "X"
    )
    private val newApp = LaunchableApp("p.new", "c.new", "New", 0L)

    private fun model(vararg items: LauncherItem) = LauncherModel(items = items.toList(), pageCount = 2)

    private fun LauncherModel.byId() = items.associateBy { it.id }

    private fun undone(before: LauncherModel, after: LauncherModel) =
        ItemChange.between(before, after).undone(after, cols = 5, rows = 6, dockSlots = 5)

    @Test
    fun anUntickedAppComesBackWithItsNameIconAndGestures() {
        val before = model(folder, renamed, app("b", 1), app("c", 2))
        val after = FolderChecklist.applied(before, "f", emptyList(), setOf("a"))
        assertTrue(after.items.none { it.id == "a" })
        assertEquals(before.byId(), undone(before, after).byId())
    }

    @Test
    fun aFolderThatGaveWayComesBackWhole() {
        val before = model(folder, renamed, app("b", 1))
        val after = FolderChecklist.applied(before, "f", emptyList(), setOf("a"))
        assertTrue(after.items.none { it.id == "f" })
        assertEquals(before.byId(), undone(before, after).byId())
    }

    @Test
    fun theAppsTickedInTheSameGoLeaveAgain() {
        val before = model(folder, renamed, app("b", 1))
        // The new app alone is left, and has the folder's place on the page.
        val after = FolderChecklist.applied(before, "f", listOf(newApp to "n"), setOf("a", "b"))
        assertEquals(listOf("n"), after.items.map { it.id })
        assertEquals(before.byId(), undone(before, after).byId())
    }

    @Test
    fun whatChangedSinceIsLeftAlone() {
        val before = model(folder, renamed, app("b", 1), app("c", 2))
        val after = FolderChecklist.applied(before, "f", emptyList(), setOf("a"))
        val later = after.copy(items = after.items.map { if (it.id == "b") it.copy(label = "Bee") else it })
        val back = ItemChange.between(before, after).undone(later, cols = 5, rows = 6, dockSlots = 5)
        assertEquals("Bee", back.byId().getValue("b").label)
        assertEquals(renamed, back.byId()["a"])
    }

    // Move to Home's Undo puts back what ItemRemoval.taken() names.
    @Test
    fun anAppMovedHomeGoesBackAndSoDoesTheFolderItEmptied() {
        val before = model(folder, renamed, app("b", 1))
        val taken = ItemRemoval.taken(before, "a")
        val moved = before.copy(
            items = before.items.map {
                if (it.id == "a") it.copy(container = ContainerType.WORKSPACE, folderId = null, page = 0) else it
            }
        )
        val after = LauncherRepository.withSparseFolderDissolved(moved, "f")
        assertTrue(after.items.none { it.id == "f" })
        assertEquals(before.byId(), ItemRemoval.replaced(after, taken, 5, 6, dockSlots = 5).byId())
    }
}
