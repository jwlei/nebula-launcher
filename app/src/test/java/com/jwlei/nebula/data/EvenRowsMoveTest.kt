package com.jwlei.nebula.data

import com.jwlei.nebula.ui.IndexApps
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelOverride
import com.jwlei.nebula.ui.LabelStyler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// Even row spacing, from a switch on each page to one on Icons and labels
// that a page's Custom labels can set otherwise.
class EvenRowsMoveTest {

    private val pages = listOf(LabelContext.DRAWER, LabelContext.FOLDER, LabelContext.INDEX, LabelContext.SEARCH)

    private fun shown(prefs: LauncherPrefs) = pages.map { LabelStyler.evenRows(it, prefs) }

    private fun own(prefs: LauncherPrefs, page: LabelContext) = LabelConfig.decode(prefs.labelConfig).of(page).evenRows

    @Test
    fun `with nothing set nothing moves`() {
        val prefs = LauncherPrefs()
        assertSame(prefs, EvenRowsMove.carried(prefs))
        val everywhere = LauncherPrefs(labelEvenRows = true)
        assertSame(everywhere, EvenRowsMove.carried(everywhere))
        assertEquals(listOf(true, true, true, true), shown(everywhere))
    }

    @Test
    fun `on for the drawer and the folders is on for everything`() {
        val moved = EvenRowsMove.carried(
            LauncherPrefs(drawer = DrawerPrefs(drawerEvenRows = true), folders = FolderPrefs(folderEvenRows = true))
        )
        assertTrue(moved.labelEvenRows)
        assertFalse(moved.drawer.drawerEvenRows || moved.folders.folderEvenRows)
        assertEquals("", moved.labelConfig)
        assertEquals(listOf(true, true, true, true), shown(moved))
    }

    @Test
    fun `on for one page stays that page's own`() {
        val moved = EvenRowsMove.carried(LauncherPrefs(drawer = DrawerPrefs(drawerEvenRows = true)))
        assertFalse(moved.labelEvenRows || moved.drawer.drawerEvenRows)
        assertEquals(true, own(moved, LabelContext.DRAWER))
        // Search goes by the drawer, as it did.
        val pages = listOf(LabelContext.DRAWER, LabelContext.FOLDER, LabelContext.SEARCH)
        assertEquals(listOf(true, false, true), pages.map { LabelStyler.evenRows(it, moved) })
        assertEquals(moved, EvenRowsMove.carried(moved))
    }

    @Test
    fun `a page's own labels keep their values, and ones switched off give way`() {
        val sized = LabelConfig().with(LabelContext.FOLDER, LabelOverride(size = 14)).encode()
        val kept = EvenRowsMove.carried(
            LauncherPrefs(folders = FolderPrefs(folderEvenRows = true), labelConfig = sized)
        )
        assertEquals(LabelOverride(size = 14, evenRows = true), LabelConfig.decode(kept.labelConfig).folder)
        val off = LabelConfig().with(LabelContext.FOLDER, LabelOverride(size = 14, off = true)).encode()
        val gone = EvenRowsMove.carried(LauncherPrefs(folders = FolderPrefs(folderEvenRows = true), labelConfig = off))
        assertEquals(LabelOverride(evenRows = true), LabelConfig.decode(gone.labelConfig).folder)
    }

    @Test
    fun `Search by index with a layout of its own keeps what it showed`() {
        val own = IndexApps.with(
            LauncherPrefs(drawer = DrawerPrefs(drawerEvenRows = true), folders = FolderPrefs(folderEvenRows = true))
        ) { copy(own = true) }
        val apart = EvenRowsMove.carried(own)
        assertTrue(apart.labelEvenRows)
        assertEquals(false, own(apart, LabelContext.INDEX))
        val on = EvenRowsMove.carried(IndexApps.with(LauncherPrefs()) { copy(own = true, evenRows = true) })
        assertFalse(on.labelEvenRows)
        assertEquals(true, own(on, LabelContext.INDEX))
        assertFalse(IndexApps.stored(on).evenRows)
        assertEquals(on, EvenRowsMove.carried(on))
    }

    @Test
    fun `search results are the drawer's until Search has labels of its own`() {
        val drawer = LabelConfig().with(LabelContext.DRAWER, LabelOverride(singleLine = false, evenRows = true))
        val follows = LauncherPrefs(labelConfig = drawer.encode())
        assertEquals(LabelContext.DRAWER, drawer.place(LabelContext.SEARCH))
        assertTrue(LabelStyler.evenRows(LabelContext.SEARCH, follows))
        assertFalse(LabelStyler.singleLineFor(LabelContext.SEARCH, follows))
        val apart = follows.copy(
            labelConfig = drawer.with(LabelContext.SEARCH, LabelOverride(evenRows = false)).encode()
        )
        assertEquals(LabelContext.SEARCH, LabelConfig.decode(apart.labelConfig).place(LabelContext.SEARCH))
        assertFalse(LabelStyler.evenRows(LabelContext.SEARCH, apart))
        // What it does not set is Icons and labels', not the drawer's.
        assertTrue(LabelStyler.singleLineFor(LabelContext.SEARCH, apart))
    }

    @Test
    fun `the home screen and the dock have no rows to space`() {
        val prefs = LauncherPrefs(labelEvenRows = true)
        assertFalse(LabelStyler.evenRows(LabelContext.DESKTOP, prefs))
        assertFalse(LabelStyler.evenRows(LabelContext.DOCK, prefs))
    }
}
