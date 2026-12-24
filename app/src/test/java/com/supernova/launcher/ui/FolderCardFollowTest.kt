package com.supernova.launcher.ui

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// An open folder card shows what its folder holds now, and closes with it.
class FolderCardFollowTest {

    private val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER)

    private fun app(id: String, rank: Int = 0) = LauncherItem(
        id = id, itemType = ItemType.APP, container = ContainerType.FOLDER, folderId = "f", rank = rank
    )

    private val a = app("a")
    private val b = app("b")
    private val c = app("c")

    @Test
    fun theSameAppsKeepTheCardAsItIs() {
        assertEquals(FolderCardFollow.Keep, FolderCardFollow.step(listOf(a, b, c), listOf(a, b, c)))
    }

    @Test
    fun anOrderMovedInTheCardIsTheCardsOwn() {
        assertEquals(FolderCardFollow.Keep, FolderCardFollow.step(listOf(b, a, c), listOf(a, b, c)))
    }

    @Test
    fun aFolderInsideShowsItsNewNameInTheCardsOrder() {
        val inner = app("in").copy(itemType = ItemType.FOLDER, label = "Old")
        val renamed = inner.copy(label = "New")
        val step = FolderCardFollow.step(listOf(b, inner, a), listOf(a, b, renamed))
        assertEquals(listOf(b, renamed, a), (step as FolderCardFollow.Show).members)
    }

    @Test
    fun anUninstalledAppLeavesTheCard() {
        val step = FolderCardFollow.step(listOf(a, b, c), listOf(a, c))
        assertTrue(step is FolderCardFollow.Show)
        assertEquals(listOf(a, c), (step as FolderCardFollow.Show).members)
    }

    @Test
    fun theCardClosesWhenItsFolderIsGoneOrEmpty() {
        assertEquals(FolderCardFollow.Close, FolderCardFollow.step(listOf(a, b), null))
        assertEquals(FolderCardFollow.Close, FolderCardFollow.step(listOf(a, b), emptyList()))
    }

    @Test
    fun aCardOpenedEmptyStaysOpen() {
        assertEquals(FolderCardFollow.Keep, FolderCardFollow.step(emptyList(), emptyList()))
    }

    @Test
    fun aHomeFoldersMembersAreInItsOrder() {
        val other = LauncherItem(id = "x", itemType = ItemType.APP)
        val items = listOf(folder, app("b", rank = 1), other, app("a", rank = 0))
        assertEquals(listOf("a", "b"), FolderCardFollow.homeMembers(items, "f")?.map { it.id })
    }

    @Test
    fun aFolderThatIsGoneHasNoMembers() {
        assertNull(FolderCardFollow.homeMembers(listOf(a, b), "f"))
    }

    private val folderInside = app("in").copy(itemType = ItemType.FOLDER)

    private fun inside(id: String, folderId: String = "in", rank: Int = 0) =
        app(id, rank).copy(folderId = folderId)

    // Undo in the card of the folder a removal was made in a folder of: the
    // members are the same, and that folder's tile is a picture of one more.
    @Test
    fun anAppPutBackIntoAFolderInsideIsAChangeInside() {
        val without = listOf(folder, a, folderInside, inside("x"))
        val with = without + inside("y", rank = 1)
        assertEquals(
            FolderCardFollow.homeMembers(without, "f"), FolderCardFollow.homeMembers(with, "f")
        )
        assertNotEquals(FolderCardFollow.homeInside(without, "f"), FolderCardFollow.homeInside(with, "f"))
    }

    @Test
    fun theCardsOwnAppsAreNotInside() {
        assertEquals(
            FolderCardFollow.homeInside(listOf(folder, a, folderInside, inside("x")), "f"),
            FolderCardFollow.homeInside(listOf(folder, a, b, c, folderInside, inside("x")), "f")
        )
        assertTrue(FolderCardFollow.homeInside(listOf(folder, a, b), "f").isEmpty())
    }

    @Test
    fun aFolderInsideIsFollowedToItsOwnFoldersAndByItsOrder() {
        val deeper = inside("deep").copy(itemType = ItemType.FOLDER)
        val items = listOf(folder, folderInside, deeper, inside("x", rank = 1), inside("z", folderId = "deep"))
        assertEquals(
            listOf("deep" to "z", "in" to "deep", "in" to "x"), FolderCardFollow.homeInside(items, "f")
        )
        val moved = items.map { if (it.id == "x") it.copy(rank = -1) else it }
        assertEquals(
            listOf("deep" to "z", "in" to "x", "in" to "deep"), FolderCardFollow.homeInside(moved, "f")
        )
    }
}
