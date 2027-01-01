package com.jwlei.nebula.ui

import com.jwlei.nebula.data.AllTab
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class AllFoldersTest {

    private val lettered = DrawerFolderPlace.with(LauncherPrefs(), DrawerFolderPlace.LETTER_FIRST)

    private fun prefs(folders: AllFolders) =
        DrawerExtras.with(lettered) { copy(allTab = AllTab(folders = folders)) }

    private fun place(folders: AllFolders, tab: String?) =
        DrawerFolderPlace.of(DrawerTabOrder.shown(prefs(folders), tab))

    @Test
    fun `All has its folders where it says, the other tabs as set for the drawer`() {
        assertEquals(DrawerFolderPlace.TOP, place(AllFolders.TOP, null))
        assertEquals(DrawerFolderPlace.BOTTOM, place(AllFolders.BOTTOM, null))
        AllFolders.entries.forEach { assertEquals(DrawerFolderPlace.LETTER_FIRST, place(it, "games")) }
    }

    @Test
    fun `as set, All goes by the drawer's own`() {
        val prefs = prefs(AllFolders.AS_SET)
        assertSame(prefs, DrawerTabOrder.shown(prefs, null))
    }

    @Test
    fun `folders are hidden only beside tabs`() {
        val prefs = prefs(AllFolders.HIDDEN)
        assertEquals(AllFolders.HIDDEN, AllFolders.of(prefs, besideTabs = true))
        assertEquals(AllFolders.AS_SET, AllFolders.of(prefs, besideTabs = false))
    }
}
