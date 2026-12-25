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

    // Every folder, a window or full screen, takes the one shade the
    // Folders page shows: unset, the page's way of opening's own.
    @Test
    fun `every folder takes the shade of the Folders page's way of opening`() {
        assertEquals(0, FolderBehind.dimOf(LauncherPrefs(folderMode = FolderMode.WINDOW)))
        assertEquals(
            FolderBehind.FULL_SCREEN_DIM,
            FolderBehind.dimOf(LauncherPrefs(folderMode = FolderMode.IMMERSIVE))
        )
    }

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
    fun `a set shade is every folder's whatever the page opens as`() {
        assertEquals(30, FolderBehind.dimOf(LauncherPrefs(folderMode = FolderMode.WINDOW, folderDim = 30)))
        assertEquals(30, FolderBehind.dimOf(LauncherPrefs(folderMode = FolderMode.IMMERSIVE, folderDim = 30)))
    }
}
