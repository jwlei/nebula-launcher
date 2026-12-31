package com.jwlei.nebula.data

import kotlinx.serialization.json.Json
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

    // Supernova 0.4.0 stores a dock widget at its first slot's rank, as wide
    // as the slots it takes, and knows nothing of units or dock rows.
    @Test
    fun aSupernovaDockWidgetKeepsItsSlots() {
        val stored = """{"version":6,"items":[
            {"id":"a","itemType":"APP","container":"DOCK","rank":5,"label":"a","packageName":"com.a","className":"M"},
            {"id":"w","itemType":"WIDGET","container":"DOCK","rank":6,"spanX":3,"spanY":1,"halfCells":false,
             "appWidgetId":7,"widgetProvider":"com.w/.W"}]}"""
        val model = ModelMigrations.migrate(Json.decodeFromString<LauncherModel>(stored))
        val restored = RestoredLayout.of(model, { _, _ -> true }, { _, _ -> false }).model
        val prefs = LauncherPrefs(dock = DockPrefs(dockCount = 5, dockPages = 2))
        val widget = DockSpans.shown(restored.items, DockSpans.Grid.of(prefs)).single { it.isWidget }
        assertEquals(listOf(6, 3, 1), listOf(widget.rank, widget.spanX, widget.spanY))
        assertEquals(5, restored.items.single { it.id == "a" }.rank)
    }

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
