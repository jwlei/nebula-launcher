package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderBehindTest {

    // Until the shade is set, each way of opening keeps the one it had.
    @Test
    fun `an unset shade is the way of opening's own`() {
        assertEquals(0, FolderBehind.dimFor(FolderBehind.DIM_AUTO, fullScreen = false))
        assertEquals(FolderBehind.FULL_SCREEN_DIM, FolderBehind.dimFor(FolderBehind.DIM_AUTO, fullScreen = true))
    }

    // Set, it is the same for both, none included.
    @Test
    fun `a set shade holds for a window and for full screen`() {
        assertEquals(40, FolderBehind.dimFor(40, fullScreen = false))
        assertEquals(40, FolderBehind.dimFor(40, fullScreen = true))
        assertEquals(0, FolderBehind.dimFor(0, fullScreen = true))
    }

    @Test
    fun `the shade goes from none to all black`() {
        assertEquals(100, FolderBehind.dimFor(100, fullScreen = false))
        assertEquals(255, FolderBehind.alphaOf(100))
        assertEquals(0, FolderBehind.alphaOf(0))
        assertEquals(128, FolderBehind.alphaOf(50))
    }

    // Unset, the Folders page's bars read what its way of opening has.
    @Test
    fun `an unset bar reads the shade of the Folders page's way of opening`() {
        for (over in FolderOver.entries) {
            assertEquals(0, bar(LauncherPrefs(folderMode = FolderMode.WINDOW), over))
            assertEquals(FolderBehind.FULL_SCREEN_DIM, bar(LauncherPrefs(folderMode = FolderMode.IMMERSIVE), over))
        }
    }

    private fun bar(prefs: LauncherPrefs, over: FolderOver) = FolderBehindEffect.DARKEN.shown(prefs, over)

    // A folder that opens full screen of its own way, the page saying
    // window: unset, it has the full-screen shade; a window has none,
    // whatever the page says.
    @Test
    fun `an unset shade follows how the folder itself opens`() {
        val windowPage = LauncherPrefs(folderMode = FolderMode.WINDOW)
        val fullPage = LauncherPrefs(folderMode = FolderMode.IMMERSIVE)
        val fullScreen = FolderBehind.dimOf(windowPage, FolderMode.IMMERSIVE, FolderOver.HOME)
        assertEquals(FolderBehind.FULL_SCREEN_DIM, fullScreen)
        assertEquals(0, FolderBehind.dimOf(fullPage, FolderMode.WINDOW, FolderOver.HOME))
    }

    @Test
    fun `a set shade wins for a folder of its own way too`() {
        val set = LauncherPrefs(folderMode = FolderMode.WINDOW, folderDim = 20)
        assertEquals(20, FolderBehind.dimOf(set, FolderMode.IMMERSIVE, FolderOver.HOME))
        assertEquals(20, FolderBehind.dimOf(set, FolderMode.WINDOW, FolderOver.HOME))
    }

    @Test
    fun `a set bar reads the same whatever the page opens as`() {
        for (mode in FolderMode.entries) for (over in FolderOver.entries) {
            assertEquals(30, bar(LauncherPrefs(folderMode = mode, folderDim = 30), over))
        }
    }

    // On a home page, in the home dock, by a gesture, from search over the
    // home screen or from a Folder widget: no drawer on screen. In the
    // drawer's list, grid or dock, in Search by index, or from search over the
    // drawer, a home folder too: the drawer is.
    @Test
    fun `a folder takes the amounts of what is on screen under it`() {
        val prefs = FolderBehindEffect.BLUR.set(
            FolderBehindEffect.DARKEN.set(LauncherPrefs(folderDim = 100), FolderOver.DRAWER, 0), FolderOver.DRAWER, 60
        )
        fun behind(drawerShown: Boolean) = FolderOver.of(drawerShown).let {
            FolderBehind.dimOf(prefs, FolderMode.WINDOW, it) to FolderBehind.blurOf(prefs, it)
        }
        assertEquals(100 to 0, behind(drawerShown = false))
        assertEquals(0 to 60, behind(drawerShown = true))
    }
}
