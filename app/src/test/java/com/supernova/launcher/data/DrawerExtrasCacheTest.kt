package com.supernova.launcher.data

import com.supernova.launcher.widget.FolderWidgetSettings.HeaderAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

// Nebula: the drawer's extras are asked for per bind and per draw, so the
// last string read isn't parsed again (DrawerExtras.decode).
class DrawerExtrasCacheTest {

    @Test
    fun theSameStringIsReadOnce() {
        val stored = DrawerExtras(locked = true).encode()
        // Another String of the same text, as a pref read hands over.
        assertSame(DrawerExtras.decode(stored), DrawerExtras.decode(String(stored.toCharArray())))
    }

    @Test
    fun anotherStringIsReadAfresh() {
        val locked = DrawerExtras.decode(DrawerExtras(locked = true).encode())
        val open = DrawerExtras.decode(DrawerExtras(locked = false).encode())
        assertNotEquals(locked, open)
        assertEquals(DrawerExtras(), DrawerExtras.decode(""))
        assertEquals(DrawerExtras(), DrawerExtras.decode("not json"))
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

    @Test
    fun theNamesPlaceOnAFolderComesBackAsStored() {
        for (at in HeaderAt.entries) {
            val stored = DrawerExtras(folderNameAt = at, folderLooks = mapOf("g1" to FolderLook(nameAt = at)))
            assertEquals(stored, DrawerExtras.decode(stored.encode()))
        }
    }

    // At the foot, where it was before it could be set, and for a place
    // this build doesn't know.
    @Test
    fun aStoreThatSaysNoPlaceForTheNameHasItAtTheFoot() {
        val before = DrawerExtras.decode("""{"locked":true,"folderLooks":{"g1":{"showName":true}}}""")
        assertEquals(HeaderAt.BOTTOM_START, before.folderNameAt)
        assertEquals(FolderLook(showName = true), before.lookOf("g1"))
        assertEquals(DrawerExtras(locked = true), DrawerExtras.decode("""{"locked":true,"folderNameAt":"MIDDLE"}"""))
    }
}
