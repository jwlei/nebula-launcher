package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// An open folder's Scroll hint: where it shows, and as what.
class FolderScrollHintTest {

    @Test
    fun `it is a soft edge until it is set or switched off`() {
        assertEquals(MenuHintLook.SOFT_EDGE, FolderScrollHint.of(LauncherPrefs()))
        assertNull(FolderScrollHint.of(DrawerExtras.with(LauncherPrefs()) { copy(folderScrollHint = false) }))
    }

    @Test
    fun `a folder that scrolls up and down shows the look set`() {
        assertEquals(MenuHintLook.SOFT_ARROW, FolderScrollHint.shown(MenuHintLook.SOFT_ARROW, FolderScroll.VERTICAL))
        assertNull(FolderScrollHint.shown(null, FolderScroll.VERTICAL))
    }

    // Its dots say there is more.
    @Test
    fun `a folder that turns pages has none`() {
        assertNull(FolderScrollHint.shown(MenuHintLook.SOFT_EDGE, FolderScroll.HORIZONTAL))
    }

    // The menu's other looks are drawn for its rows.
    @Test
    fun `a look a folder has no drawing for is the soft edge`() {
        assertEquals(MenuHintLook.SOFT_EDGE, FolderScrollHint.shown(MenuHintLook.SCROLLBAR, FolderScroll.VERTICAL))
    }
}
