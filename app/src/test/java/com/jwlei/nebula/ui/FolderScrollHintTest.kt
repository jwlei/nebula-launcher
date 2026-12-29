package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// An open folder's Scroll hint: where it shows.
class FolderScrollHintTest {

    @Test
    fun `it is on until it is switched off`() {
        assertTrue(DrawerExtras().folderScrollHint)
    }

    @Test
    fun `a folder that scrolls up and down shows it`() {
        assertTrue(FolderScrollHint.shows(on = true, FolderScroll.VERTICAL))
        assertFalse(FolderScrollHint.shows(on = false, FolderScroll.VERTICAL))
    }

    // Its dots say there is more.
    @Test
    fun `a folder that turns pages has none`() {
        assertFalse(FolderScrollHint.shows(on = true, FolderScroll.HORIZONTAL))
    }
}
