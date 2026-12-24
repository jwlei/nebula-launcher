package com.supernova.launcher.data

import com.supernova.launcher.modes.HomePiece
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// What an automatic backup's card counts and names, and its small picture
// (AutoBackupSummary, BackupHomePage).
class AutoBackupSummaryTest {

    private fun app(
        id: String, container: ContainerType = ContainerType.WORKSPACE, x: Int = 0, page: Int = 0, rank: Int = 0
    ) = LauncherItem(
        id = id, itemType = ItemType.APP, container = container, page = page, cellX = x, rank = rank,
        label = id, packageName = "com.$id", className = "com.$id.Main"
    )

    private fun member(id: String, folder: String, rank: Int) =
        app(id, ContainerType.FOLDER, rank = rank).copy(folderId = folder)

    private val folder = LauncherItem(id = "games", itemType = ItemType.FOLDER, cellX = 2, label = "Games")
    private val widget = LauncherItem(
        id = "clock", itemType = ItemType.WIDGET, cellY = 2, spanX = 3, spanY = 2, widgetProvider = "com.clock/.Big"
    )

    private fun summary(
        model: LauncherModel, prefs: LauncherPrefs = LauncherPrefs(), unnamed: Set<String> = emptySet()
    ) = AutoBackupSummary.of(Setup(model, prefs), unnamed)

    @Test
    fun aFolderIsCountedOnceWhateverItHolds() {
        val items = listOf(app("maps"), app("mail", x = 1), folder, member("chess", "games", 0), widget)
        val summary = summary(LauncherModel(items = items, pageCount = 3), LauncherPrefs(gridCols = 4, gridRows = 7))
        assertEquals(listOf(2, 1, 1), listOf(summary.apps, summary.folders, summary.widgets))
        assertEquals(3, summary.pages)
        assertEquals(4 to 7, summary.grid)
    }

    @Test
    fun aStylesPieceIsNoWidgetAndItsHomeScreenHasNoGrid() {
        val piece = widget.copy(id = "piece", widgetProvider = HomePiece.INDEX.provider)
        val prefs = HomeScreens.edited(LauncherPrefs()) { copy(experimental = true, mode = LauncherMode.INDEX) }
        val summary = summary(LauncherModel(items = listOf(piece, app("maps", ContainerType.DOCK))), prefs)
        assertEquals(LauncherMode.INDEX, summary.mode)
        assertEquals(0, summary.widgets)
        assertNull(summary.grid)
        assertEquals(emptyList<String>(), summary.dock)
    }

    @Test
    fun drawerTabsAndFoldersAreCountedApart() {
        val groups = listOf(
            DrawerGroup("Work", emptySet()), DrawerGroup("Play", emptySet()),
            DrawerGroup("Google", emptySet(), type = DrawerGroupType.FOLDER)
        )
        val summary = summary(LauncherModel(), LauncherPrefs(drawerGroups = groups.map { it.encode() }.toSet()))
        assertEquals(2 to 1, summary.tabs to summary.drawerFolders)
    }

    @Test
    fun theDockIsNamedInOrderAndNotPastItsLastSlot() {
        val dock = listOf("c", "a", "b", "left").zip(listOf(2, 0, 1, 9)) { id, rank ->
            app(id, ContainerType.DOCK, rank = rank)
        }
        assertEquals("a, b, c", summary(LauncherModel(items = dock)).dockLine)
    }

    @Test
    fun aPrivateAppInTheDockIsOnlyCounted() {
        val dock = listOf("phone", "secret").mapIndexed { rank, id -> app(id, ContainerType.DOCK, rank = rank) }
        // Another entry of the same app: the whole app is private.
        val summary = summary(LauncherModel(items = dock), unnamed = setOf("0/com.secret/com.secret.Other"))
        assertEquals("phone +1", summary.dockLine)
        assertEquals("", summary(LauncherModel(items = dock.drop(1)), unnamed = setOf("0/com.secret/x")).dockLine)
    }

    @Test
    fun thePictureShowsTheHomePageAndTheDocksFirstPage() {
        val items = listOf(
            app("first"), app("home", page = 1, x = 3), app("low", ContainerType.DOCK, rank = 1),
            app("high", ContainerType.DOCK, rank = 6), app("next", ContainerType.DOCK, rank = 11)
        )
        val prefs = LauncherPrefs(dockCount = 5, dockRows = 2, dockPages = 2)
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

    @Test
    fun thePictureHidesAPrivateAppAlsoInsideAFolder() {
        val items = listOf(app("secret"), folder, member("b", "games", 1), member("secret2", "games", 0)
            .copy(packageName = "com.secret"), member("a", "games", 0))
        val page = BackupHomePage.of(Setup(LauncherModel(items = items), LauncherPrefs()), setOf("0/com.secret/x"))
        assertTrue(page.tiles.single { it.item.id == "secret" }.hidden)
        assertEquals(listOf("a", "b"), page.tiles.single { it.item.id == "games" }.members.map { it.id })
    }
}
