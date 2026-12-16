package com.supernova.launcher.ui

import com.supernova.launcher.data.HomeLayout
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.ScreenLayout
import org.junit.Assert.assertEquals
import org.junit.Test

// Nebula: the home screen's last icons are kept for the items the model
// still holds, and only for them (LiveItemIds).
class LiveItemIdsTest {

    private fun item(id: String, folderId: String? = null) =
        LauncherItem(id = id, itemType = ItemType.APP, folderId = folderId)

    @Test
    fun theShownItemsAndFolderMembersAreLive() {
        val model = LauncherModel(items = listOf(item("a"), item("folder"), item("m", folderId = "folder")))
        assertEquals(setOf("a", "folder", "m"), LiveItemIds.of(model))
    }

    @Test
    fun otherModesAndScreensStayLive() {
        val model = LauncherModel(
            items = listOf(item("a")),
            layouts = mapOf("list" to HomeLayout(items = listOf(item("b")))),
            screens = mapOf(
                "outer" to ScreenLayout(
                    home = HomeLayout(items = listOf(item("c"))),
                    layouts = mapOf("list" to HomeLayout(items = listOf(item("d"))))
                )
            )
        )
        assertEquals(setOf("a", "b", "c", "d"), LiveItemIds.of(model))
    }

    @Test
    fun aRemovedItemIsNot() {
        val before = LauncherModel(items = listOf(item("a"), item("b")))
        val after = before.copy(items = listOf(item("a")))
        val cache = mutableMapOf("a" to 1, "b" to 2)
        cache.keys.retainAll(LiveItemIds.of(after))
        assertEquals(setOf("a"), cache.keys)
    }
}
