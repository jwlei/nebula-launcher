package com.supernova.launcher.data

import com.supernova.launcher.ui.FolderAnimation
import com.supernova.launcher.ui.MenuAnimation
import com.supernova.launcher.ui.MenuHintLook
import com.supernova.launcher.widget.FolderWidgetSettings.HeaderAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

// Nebula: the settings kept together in DrawerExtras, as they are stored and
// read back. What only the drawer dock keeps there is DrawerDockTest's.
class DrawerExtrasTest {

    // They are asked for per bind and per draw, so the last string read isn't
    // parsed again (DrawerExtras.decode).
    @Test
    fun theSameStringIsReadOnce() {
        val stored = DrawerExtras(locked = true).encode()
        // Another String of the same text, as a pref read hands over.
        assertSame(DrawerExtras.decode(stored), DrawerExtras.decode(String(stored.toCharArray())))
    }

    @Test
    fun theAllTabComesBackAsStored() {
        val tab = AllTab("Everything", setOf("#1", "Games"), "pack.id", "ic_all", "cGhvdG8=", iconRaw = true)
        val stored = DrawerExtras(locked = true, allTab = tab)
        assertEquals(stored, DrawerExtras.decode(stored.encode()))
    }

    // What an install from before All could be changed has stored, and a
    // newer one's with something this build doesn't know.
    @Test
    fun settingsStoredWithoutTheAllTabOrWithMoreInItAreStillRead() {
        assertEquals(DrawerExtras(locked = true), DrawerExtras.decode("""{"locked":true}"""))
        val newer = """{"locked":true,"allTab":{"name":"Everything","color":3}}"""
        assertEquals(DrawerExtras(locked = true, allTab = AllTab(name = "Everything")), DrawerExtras.decode(newer))
    }

    // What an install from before each setting has: what it always did.
    @Test
    fun aStoreFromBeforeASettingKeepsWhatItAlwaysDid() {
        val before = DrawerExtras.decode("""{"locked":true,"folderLooks":{"g1":{"showName":true}}}""")
        listOf(
            Triple("locked", true, before.locked),
            Triple("menuArrow", true, before.menuArrow),
            Triple("menuScrollHint", true, before.menuScrollHint),
            Triple("menuHintLook", MenuHintLook.SOFT_EDGE, before.menuHintLook),
            Triple("menuAnimation", MenuAnimation.GROW, before.menuAnimation),
            Triple("folderAnimation", FolderAnimation.GROW, before.folderAnimation),
            // At the foot, for all folders and for one with a look of its own.
            Triple("folderNameAt", HeaderAt.BOTTOM_START, before.folderNameAt),
            Triple("folderLooks", FolderLook(showName = true), before.lookOf("g1")),
            Triple("badgePops", false, before.badgePops),
            // Like the other dots until marked (Supernova #687).
            Triple("indicatorHome", false, before.indicatorHome),
            Triple("keepEmptyPage", true, before.keepEmptyPage),
            Triple("showBlankIcons", false, before.showBlankIcons)
        ).forEach { (key, always, read) -> assertEquals(key, always, read) }
    }

    // A newer version's backup: that setting is the default, the rest is kept.
    @Test
    fun aNameThisBuildDoesNotKnowIsTheDefault() {
        listOf(
            "menuHintLook" to "SPARKLES",
            "menuAnimation" to "SPARKLES",
            "folderAnimation" to "ORIGAMI",
            "folderNameAt" to "MIDDLE"
        ).forEach { (key, name) ->
            assertEquals(key, DrawerExtras(locked = true), DrawerExtras.decode("""{"locked":true,"$key":"$name"}"""))
        }
    }

    @Test
    fun aChangedSettingComesBackAsStored() {
        val changed = listOf(
            DrawerExtras(menuArrow = false),
            DrawerExtras(menuScrollHint = false, menuHintLook = MenuHintLook.SCROLLBAR),
            DrawerExtras(menuAnimation = MenuAnimation.ROWS),
            DrawerExtras(badgePops = true),
            DrawerExtras(indicatorHome = true)
        ) + FolderAnimation.entries.map { DrawerExtras(folderAnimation = it) } +
            HeaderAt.entries.map {
                DrawerExtras(folderNameAt = it, folderLooks = mapOf("g1" to FolderLook(nameAt = it)))
            }
        changed.forEach { assertEquals(it.encode(), it, DrawerExtras.decode(it.encode())) }
    }
}
