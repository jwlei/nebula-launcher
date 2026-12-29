package com.jwlei.nebula.ui

import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.LauncherPrefs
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

    // On a home page, in the home dock, by a gesture, from search over the
    // home screen or from a Folder widget: no drawer on screen. In the
    // drawer's list, grid or dock, in Search by index, or from search over the
    // drawer, a home folder too: the drawer is.
    @Test
    fun `a folder takes the amounts of what is on screen under it`() {
        val prefs = FolderBehindEffect.BLUR.set(
            FolderBehindEffect.DARKEN.set(LauncherPrefs(folders = FolderPrefs(folderDim = 100)), FolderOver.DRAWER, 0),
            FolderOver.DRAWER, 60
        )
        fun behind(drawerShown: Boolean) = FolderOver.of(drawerShown).let {
            FolderBehind.dimOf(prefs, FolderMode.WINDOW, it) to FolderBehind.blurOf(prefs, it)
        }
        assertEquals(100 to 0, behind(drawerShown = false))
        assertEquals(0 to 60, behind(drawerShown = true))
    }
}
