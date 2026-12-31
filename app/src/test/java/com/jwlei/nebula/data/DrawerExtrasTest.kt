package com.jwlei.nebula.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.jwlei.nebula.ui.FolderAnimation
import com.jwlei.nebula.ui.MenuAnimation
import com.jwlei.nebula.ui.FolderHint
import com.jwlei.nebula.ui.MenuHintLook
import com.jwlei.nebula.widget.FolderWidgetSettings.HeaderAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import kotlinx.serialization.descriptors.elementNames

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
            Triple("menuContextDivider", true, before.menuContextDivider),
            Triple("menuScrollHint", true, before.menuScrollHint),
            Triple("menuHintLook", MenuHintLook.SOFT_EDGE, before.menuHintLook),
            Triple("menuAnimation", MenuAnimation.GROW, before.menuAnimation),
            Triple("folderAnimation", FolderAnimation.GROW, before.folderAnimation),
            // At the foot, for all folders and for one with a look of its own.
            Triple("folderNameAt", HeaderAt.BOTTOM_START, before.folderNameAt),
            Triple("folderScrollHint", true, before.folderScrollHint),
            Triple("folderHintScroll", FolderHint.SOFT_EDGE, before.folderHintScroll),
            // Pages had their dots.
            Triple("folderHintPages", FolderHint.DOTS, before.folderHintPages),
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
            "folderHintScroll" to "SPARKLES",
            "captureMethod" to "TELEPATHY",
            "menuAnimation" to "SPARKLES",
            "menuContextAt" to "MIDDLE",
            "folderAnimation" to "ORIGAMI",
            "folderNameAt" to "MIDDLE",
            "smartKind" to "STACKS"
        ).forEach { (key, name) ->
            assertEquals(key, DrawerExtras(locked = true), DrawerExtras.decode("""{"locked":true,"$key":"$name"}"""))
        }
    }

    // Whichever setting it is, the rest of the drawer's setup is still there.
    @Test
    fun aValueOfTheWrongKindLosesThatSettingAlone() {
        val fields = DrawerExtras.serializer().descriptor.elementNames - "locked"
        fields.forEach { field ->
            // An array in an array is nothing any of them holds.
            val read = DrawerExtras.decode("""{"locked":true,"$field":[[1]]}""")
            assertEquals(field, DrawerExtras(locked = true), read)
        }
    }

    @Test
    fun aTextThatCantAllBeReadIsKeptWhenAChangeIsWrittenOverIt() {
        val damaged = """{"menuArrow":false,"folderAppSize":"big"}"""
        val store = mutablePreferencesOf(Pref.drawerExtras.key to damaged)

        LauncherPreferences.editDrawerExtras(store) { it }
        assertEquals("nothing changed, nothing written", damaged, store[Pref.drawerExtras.key])
        assertNull(store[StoreKeys.unreadDrawerExtras])

        LauncherPreferences.editDrawerExtras(store) { it.copy(locked = true) }
        LauncherPreferences.editDrawerExtras(store) { it.copy(badgePops = true) }
        assertEquals(
            DrawerExtras(menuArrow = false, locked = true, badgePops = true),
            DrawerExtras.decode(store[Pref.drawerExtras.key].orEmpty())
        )
        assertEquals(damaged, store[StoreKeys.unreadDrawerExtras])
    }

    @Test
    fun aChangedSettingComesBackAsStored() {
        val changed = listOf(
            DrawerExtras(menuArrow = false),
            DrawerExtras(menuContextAt = com.jwlei.nebula.ui.MenuZone.BOTTOM, menuContextDivider = false),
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

    // Smart folders' Folders or Tabs comes back as chosen; a store from
    // before the choice makes folders, as it always did.
    @Test
    fun theSmartKindComesBackAsChosen() {
        val stored = DrawerExtras(smartKind = SmartKind.TABS)
        assertEquals(stored, DrawerExtras.decode(stored.encode()))
        assertEquals(SmartKind.FOLDERS, DrawerExtras.decode("""{"locked":true}""").smartKind)
    }

    // What the sheet's Apply ticked comes back; a store from before it has none.
    @Test
    fun theConfirmedCategoriesComeBack() {
        val stored = DrawerExtras(smartConfirmed = setOf("Games", "Tools"))
        assertEquals(stored, DrawerExtras.decode(stored.encode()))
        assertEquals(emptySet<String>(), DrawerExtras.decode("""{"smartKind":"TABS"}""").smartConfirmed)
    }
}
