package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// An open folder's Scroll hint: which style each way of moving shows, and
// where its dots are.
class FolderScrollHintTest {

    private fun moving(scroll: FolderScroll) = LauncherPrefs().withFolders { copy(folderScroll = scroll) }

    @Test
    fun `each way of moving is its kind and its direction`() {
        assertEquals(FolderScroll.VERTICAL_PAGES, FolderScroll.VERTICAL.with(paged = true))
        assertEquals(FolderScroll.HORIZONTAL_SCROLL, FolderScroll.VERTICAL.with(vertical = false))
        assertEquals(FolderScroll.HORIZONTAL, FolderScroll.VERTICAL_PAGES.with(vertical = false))
        FolderScroll.entries.forEach { assertEquals(it, it.with()) }
    }

    @Test
    fun `scrolling starts on a soft edge and pages on their dots`() {
        assertEquals(FolderHint.SOFT_EDGE, FolderScrollHint.of(moving(FolderScroll.VERTICAL)))
        assertEquals(FolderHint.SOFT_EDGE, FolderScrollHint.of(moving(FolderScroll.HORIZONTAL_SCROLL)))
        assertEquals(FolderHint.DOTS, FolderScrollHint.of(moving(FolderScroll.HORIZONTAL)))
        assertEquals(FolderHint.DOTS, FolderScrollHint.of(moving(FolderScroll.VERTICAL_PAGES)))
    }

    @Test
    fun `pages and scrolling each keep the style set for them`() {
        val set = DrawerExtras.with(LauncherPrefs()) {
            copy(folderHintScroll = FolderHint.SCROLLBAR, folderHintPages = FolderHint.ARROW_STRIP)
        }
        val scrolls = set.withFolders { copy(folderScroll = FolderScroll.VERTICAL) }
        val turns = set.withFolders { copy(folderScroll = FolderScroll.HORIZONTAL) }
        assertEquals(FolderHint.SCROLLBAR, FolderScrollHint.of(scrolls))
        assertEquals(FolderHint.ARROW_STRIP, FolderScrollHint.of(turns))
    }

    // What the row on a folder's own page shows and sets: the style of the
    // folder's way, whichever way the Folders page's move.
    @Test
    fun `a style picked for one way leaves the other as it is`() {
        val pages = FolderScrollHint.withStyle(DrawerExtras(), paged = true, FolderHint.SCROLLBAR)
        assertEquals(FolderHint.SCROLLBAR, FolderScrollHint.style(pages, paged = true))
        assertEquals(FolderHint.SOFT_EDGE, FolderScrollHint.style(pages, paged = false))
        val scrolls = FolderScrollHint.withStyle(DrawerExtras(), paged = false, FolderHint.SOFT_ARROW)
        assertEquals(FolderHint.SOFT_ARROW, FolderScrollHint.style(scrolls, paged = false))
        assertEquals(FolderHint.DOTS, FolderScrollHint.style(scrolls, paged = true))
    }

    @Test
    fun `switched off there is none`() {
        val off = DrawerExtras.with(moving(FolderScroll.HORIZONTAL)) { copy(folderScrollHint = false) }
        assertNull(FolderScrollHint.of(off))
    }

    // Up and down they are at the side, drawn over the apps' frame.
    @Test
    fun `the dots are under the apps of a folder that moves sideways alone`() {
        assertTrue(FolderScrollHint.dotsUnder(FolderHint.DOTS, FolderScroll.HORIZONTAL))
        assertTrue(FolderScrollHint.dotsUnder(FolderHint.DOTS, FolderScroll.HORIZONTAL_SCROLL))
        assertFalse(FolderScrollHint.dotsUnder(FolderHint.DOTS, FolderScroll.VERTICAL))
        assertFalse(FolderScrollHint.dotsUnder(FolderHint.SOFT_EDGE, FolderScroll.HORIZONTAL))
        assertFalse(FolderScrollHint.dotsUnder(null, FolderScroll.HORIZONTAL))
    }

    @Test
    fun `a folder that scrolls has a dot for each time its window fits in it`() {
        assertEquals(1, FolderHintMath.dots(extent = 400, range = 400))
        assertEquals(2, FolderHintMath.dots(extent = 400, range = 500))
        assertEquals(3, FolderHintMath.dots(extent = 400, range = 1200))
        assertEquals(FolderHintMath.MOST_DOTS, FolderHintMath.dots(extent = 100, range = 5000))
    }

    @Test
    fun `the first dot is lit at the start and the last at the end`() {
        assertEquals(0, FolderHintMath.lit(MenuHintMath.Hidden(above = 0, below = 800), dots = 3))
        assertEquals(1, FolderHintMath.lit(MenuHintMath.Hidden(above = 400, below = 400), dots = 3))
        assertEquals(2, FolderHintMath.lit(MenuHintMath.Hidden(above = 800, below = 0), dots = 3))
    }
}
