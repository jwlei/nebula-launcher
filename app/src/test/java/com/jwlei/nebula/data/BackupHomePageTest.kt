package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The small picture on an automatic backup's card.
class BackupHomePageTest {

    private fun app(
        id: String, container: ContainerType = ContainerType.WORKSPACE, x: Int = 0, page: Int = 0, rank: Int = 0
    ) = LauncherItem(
        id = id, itemType = ItemType.APP, container = container, page = page, cellX = x, rank = rank,
        label = id, packageName = "com.$id", className = "com.$id.Main"
    )

    private fun member(id: String, folder: String, rank: Int) =
        app(id, ContainerType.FOLDER, rank = rank).copy(folderId = folder)

    private val folder = LauncherItem(id = "games", itemType = ItemType.FOLDER, cellX = 2, label = "Games")

    @Test
    fun thePictureShowsTheHomePageAndTheDocksFirstPage() {
        val items = listOf(
            app("first"), app("home", page = 1, x = 3), app("low", ContainerType.DOCK, rank = 1),
            app("high", ContainerType.DOCK, rank = 6), app("next", ContainerType.DOCK, rank = 11)
        )
        val prefs = LauncherPrefs(dock = DockPrefs(dockCount = 5, dockRows = 2, dockPages = 2))
        val model = LauncherModel(items = items, pageCount = 2, defaultPage = 1)
        val page = BackupHomePage.of(Setup(model, prefs), emptySet())
        assertEquals(listOf("home"), page.tiles.map { it.item.id })
        assertEquals(WorkspaceGeometry.cellRect(3, 0, 1, 1), page.tiles.single().rect)
        assertEquals(
            mapOf(
                "low" to WorkspaceGeometry.cellRect(1, 1, 1, 1),
                "high" to WorkspaceGeometry.cellRect(1, 0, 1, 1)
            ),
            page.dock.associate { it.item.id to it.rect }
        )
    }

    // The dock at rest: the rows always showing, not those it expands to.
    @Test
    fun thePictureShowsTheFoldedDock() {
        val items = listOf(
            app("low", ContainerType.DOCK, rank = 1), app("above", ContainerType.DOCK, rank = 6),
            app("next", ContainerType.DOCK, rank = 16)
        )
        val prefs = LauncherPrefs(
            dock = DockPrefs(dockCount = 5, dockRows = 1, dockExpandable = true, dockExpandedRows = 3, dockPages = 2)
        )
        val page = BackupHomePage.of(Setup(LauncherModel(items = items), prefs), emptySet())
        assertEquals(1, page.dockRows)
        val low = WorkspaceGeometry.cellRect(1, 0, 1, 1)
        assertEquals(mapOf("low" to low), page.dock.associate { it.item.id to it.rect })
    }

    @Test
    fun thePictureHidesAPrivateAppAlsoInsideAFolder() {
        val items = listOf(app("secret"), folder, member("b", "games", 1), member("secret2", "games", 0)
            .copy(packageName = "com.secret"), member("a", "games", 0))
        val page = BackupHomePage.of(Setup(LauncherModel(items = items), LauncherPrefs()), setOf("0/com.secret/x"))
        assertTrue(page.tiles.single { it.item.id == "secret" }.hidden)
        assertEquals(listOf("a", "b"), page.tiles.single { it.item.id == "games" }.members.map { it.id })
    }
}
