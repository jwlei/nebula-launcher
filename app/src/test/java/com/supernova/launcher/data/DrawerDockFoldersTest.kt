package com.supernova.launcher.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// A drawer folder deleted, or brought back, and its cell of the drawer dock.
class DrawerDockFoldersTest {

    private val games =
        DrawerGroup("Games", setOf("0/g/g.A"), type = DrawerGroupType.FOLDER, smart = true, id = "GAMES")
    private val mine = DrawerGroup("Mine", setOf("0/m/m.A"), type = DrawerGroupType.FOLDER, id = "#1")
    private val tab = DrawerGroup("Tab", emptySet(), id = "#2")
    private val gamesKey = DrawerDock.folderKey(games.id)
    private val mineKey = DrawerDock.folderKey(mine.id)
    private val app = DrawerDock.appKey(0, "com.a", "com.a.Main")
    private val b = DrawerDock.appKey(0, "com.b", "com.b.Main")

    private fun docked(vararg keys: String) = keys.fold(DrawerDock(enabled = true)) { dock, key ->
        dock.withAdded(null, key)
    }

    private fun edited(
        groups: List<DrawerGroup>,
        dock: DrawerDock,
        change: (List<DrawerGroup>) -> List<DrawerGroup>
    ): DrawerDock {
        val prefs = mutablePreferencesOf(
            Pref.drawerGroups.key to groups.map { it.encode() }.toSet(),
            Pref.drawerExtras.key to DrawerExtras(dock).encode()
        )
        LauncherPreferences.editDrawerGroups(prefs, change)
        return DrawerExtras.decode(prefs[Pref.drawerExtras.key].orEmpty()).dock
    }

    @Test
    fun `a deleted folder leaves an empty cell that is free again`() {
        val dock = edited(listOf(games, mine, tab), docked(app, mineKey, b)) { it - mine }
        assertEquals(listOf(app, null, b), dock.cells(null, 3))
        assertFalse(dock.isFull(null, 3))
    }

    @Test
    fun `smart folders turned off leave the dock, the user's own stay`() {
        val dock = edited(listOf(games, mine), docked(gamesKey, mineKey)) { groups -> groups.filterNot { it.smart } }
        assertEquals(listOf(null, mineKey), dock.cells(null, 2))
    }

    @Test
    fun `a folder turned into a tab leaves the dock, any other edit keeps it`() {
        val before = docked(app, mineKey)
        val retyped = edited(listOf(mine), before) { groups -> groups.map { it.copy(type = DrawerGroupType.TAB) } }
        assertFalse(retyped.holds(null, mineKey))
        val emptied = edited(listOf(mine), before) { groups -> groups.map { it.copy(members = emptySet()) } }
        assertEquals(before, emptied)
    }

    @Test
    fun `it leaves every tab's dock and the shared one, with its own gestures`() {
        val dock = docked(mineKey).copy(perTab = true).withAdded("#2", mineKey).withSwipeOpen(mineKey, true)
            .withGesture(mineKey, IconGesture.UP, "action", "Action")
        val left = dock.withoutFolders(setOf(mine.id))
        assertTrue(left.entries.isEmpty())
        assertTrue(left.gestures.isEmpty())
        assertTrue(left.swipeOpen.isEmpty())
    }

    @Test
    fun `undone, it is back in its own cells with its gestures`() {
        val before = docked(app, mineKey, b).copy(perTab = true).withAdded("#2", b).withAdded("#2", mineKey)
            .withSwipeOpen(mineKey, true).withGesture(mineKey, IconGesture.UP, "action", "Action")
        assertEquals(before, before.withoutFolders(setOf(mine.id)).withFolderBack(before, mine.id))
    }

    @Test
    fun `its cell taken since, it takes another, and the taker stays`() {
        val before = docked(app, mineKey)
        val taken = before.withoutFolders(setOf(mine.id)).withAdded(null, b)
        assertEquals(listOf(app, b, mineKey), taken.withFolderBack(before, mine.id).entriesFor(null))
        val gap = docked(app, mineKey, gamesKey, b)
        val refilled = gap.withoutFolders(setOf(mine.id, games.id)).withPlaced(null, app, 1, 4)
        assertEquals(listOf(mineKey, app, null, b), refilled.withFolderBack(gap, mine.id).cells(null, 4))
    }

    @Test
    fun `a folder that was in no dock comes back into none`() {
        val dock = docked(app)
        assertEquals(dock, dock.withFolderBack(dock, mine.id))
    }
}
