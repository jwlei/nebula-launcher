package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// What a restore writes of a backup's layout, and so what its card compares.
class RestoredLayoutTest {

    private fun item(id: String, type: ItemType = ItemType.APP, folder: String? = null) = LauncherItem(
        id = id, itemType = type, label = id, folderId = folder,
        container = if (folder == null) ContainerType.WORKSPACE else ContainerType.FOLDER,
        packageName = "com.$id".takeIf { type == ItemType.APP }, className = "Main".takeIf { type == ItemType.APP }
    )

    private val gone = item("gone")
    private val alone = item("alone", folder = "box")
    private val widget = item("widget", ItemType.WIDGET).copy(appWidgetId = 7, widgetProvider = "com.w/.W")

    @Test
    fun appsNotHereAndTheFoldersTheyEmptyAreLeftOutOnEveryHomeScreen() {
        val items = listOf(item("maps"), gone, item("box", ItemType.FOLDER), alone, widget)
        val sideways = ScreenLayout(home = HomeLayout(items))
        val backup = LauncherModel(items = items, screens = mapOf("LANDSCAPE" to sideways))
        val here = setOf("com.maps")

        val restored = RestoredLayout.of(backup, { app, _ -> app in here }, { _, _ -> false })

        val screens = listOf(restored.model.items, restored.model.screens.getValue("LANDSCAPE").home.items)
        screens.forEach { left ->
            assertEquals(listOf("maps", "widget"), left.map { it.id })
            assertNull(left.last().appWidgetId)
        }
        assertEquals(setOf("gone", "alone"), restored.skipped.map { it.id }.toSet())

        // So the card says nothing of them.
        val now = Setup(LauncherModel(items = listOf(item("maps"), widget)), LauncherPrefs())
        val diff = PlacedDiff.home(Setup(restored.model, LauncherPrefs()), now)
        assertEquals(emptyList<LauncherItem>(), diff.added)
    }
}
