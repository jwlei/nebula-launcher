package com.jwlei.nebula.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// A drawer from before All had a switch for the apps in folders keeps what it showed.
class FolderAppsMoveTest {

    // As stored by 0.5.0.1: a folder that kept its apps to itself, one never
    // asked, one that had them in All too, and a tab.
    private val games = "Games|a|0|FOLDER||move"
    private val tools = "Tools|b|1|FOLDER|smart"
    private val media = "Media|c|2|FOLDER||keep"
    private val work = "Work|d|3|TAB||keep"

    private fun drawer(vararg groups: String, extras: String = "") =
        LauncherPrefs(drawer = DrawerPrefs(drawerGroups = groups.toSet(), drawerExtras = extras))

    private fun groups(prefs: LauncherPrefs) =
        prefs.drawer.drawerGroups.mapNotNull(DrawerGroup::decode).associateBy { it.name }

    private fun hidden(prefs: LauncherPrefs): Set<String> {
        val byAll = DrawerExtras.of(prefs).allTab.hidesFolderApps
        return AllList.leftToFolders(groups(prefs).values.toList(), tabs = true) { AllList.hides(it, true, byAll) }
    }

    @Test
    fun `folders from before keep their apps where they were`() {
        val moved = FolderAppsMove.carried(drawer(games, tools, media, work))
        assertTrue(DrawerExtras.of(moved).allTab.hidesFolderApps)
        assertEquals(setOf("a", "b"), hidden(moved))
        assertNull(groups(moved).getValue("Games").hideInAll)
        assertEquals(false, groups(moved).getValue("Media").hideInAll)
        assertTrue(groups(moved).getValue("Tools").smart)
        assertTrue(work in moved.drawer.drawerGroups)
    }

    @Test
    fun `it is made once, and what is set after it stays`() {
        val moved = FolderAppsMove.carried(drawer(games))
        val shown = DrawerExtras.with(moved) { copy(allTab = allTab.copy(hidesFolderApps = false)) }
        assertSame(shown, FolderAppsMove.carried(shown))
    }

    @Test
    fun `a new drawer and one without folders keep the new default`() {
        val made = DrawerGroup("New", setOf("a"), type = DrawerGroupType.FOLDER, keepInMain = false)
        listOf(LauncherPrefs(), drawer(work), drawer(made.encode(), work)).forEach {
            assertSame(it, FolderAppsMove.carried(it))
        }
        assertEquals(emptySet<String>(), hidden(drawer(made.encode(), work)))
    }

    @Test
    fun `the store is brought along with the rest of All's tab kept`() = runTest {
        val extras = DrawerExtras(locked = true, allTab = AllTab(name = "Everything")).encode()
        val before = mutablePreferencesOf(Pref.drawerGroups.key to setOf(games, media), Pref.drawerExtras.key to extras)
        assertTrue(FolderAppsMove.Migration.shouldMigrate(before))
        val after = FolderAppsMove.Migration.migrate(before)
        val prefs = LauncherPreferences.decode(after)
        assertEquals(FolderAppsMove.carried(drawer(games, media, extras = extras)), prefs)
        assertEquals("Everything", DrawerExtras.of(prefs).allTab.name)
        assertTrue(DrawerExtras.of(prefs).locked)
        assertFalse(FolderAppsMove.Migration.shouldMigrate(after))
        assertFalse(FolderAppsMove.Migration.shouldMigrate(mutablePreferencesOf()))
    }
}
