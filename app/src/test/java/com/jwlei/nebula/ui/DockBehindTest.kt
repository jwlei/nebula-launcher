package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withFolders
import org.junit.Assert.assertEquals
import org.junit.Test

// What is done to the home screen behind the expanded dock: its own two
// amounts, and the choice they read as.
class DockBehindTest {

    private val fresh = LauncherPrefs()

    @Test
    fun `a new dock darkens the home screen behind it and blurs nothing`() {
        assertEquals(40, DockBehind.dim(fresh))
        assertEquals(0, DockBehind.blur(fresh))
        assertEquals(FolderBehindParts.DARKEN, DockBehind.parts(fresh))
    }

    @Test
    fun `nothing of the folders' is read for it`() {
        val folders = fresh.withFolders { copy(folderDim = 90, folderBehindBlur = 80) }
        assertEquals(40, DockBehind.dim(folders))
        assertEquals(0, DockBehind.blur(folders))
    }

    @Test
    fun `the choice is what the two amounts read as`() {
        fun parts(dim: Int, blur: Int) =
            DockBehind.parts(fresh.withDock { copy(dockBehindDim = dim, dockBehindBlur = blur) })
        assertEquals(FolderBehindParts.NOTHING, parts(0, 0))
        assertEquals(FolderBehindParts.DARKEN, parts(15, 0))
        assertEquals(FolderBehindParts.BLUR, parts(0, 30))
        assertEquals(FolderBehindParts.DARKEN_AND_BLUR, parts(15, 30))
    }

    @Test
    fun `a part turned on starts at an amount, one that is on keeps its own, one turned off has none`() {
        val both = DockBehind.picked(fresh.withDock { copy(dockBehindDim = 15) }, FolderBehindParts.DARKEN_AND_BLUR)
        assertEquals("kept", 15, DockBehind.dim(both))
        assertEquals(FolderBehindEffect.START_BLUR, DockBehind.blur(both))
        val none = DockBehind.picked(both, FolderBehindParts.NOTHING)
        assertEquals(0, DockBehind.dim(none))
        assertEquals(0, DockBehind.blur(none))
        assertEquals(FolderBehindEffect.START_DIM, DockBehind.dim(DockBehind.picked(none, FolderBehindParts.DARKEN)))
    }

    @Test
    fun `an amount out of range is held to it`() {
        val wild = fresh.withDock { copy(dockBehindDim = 250, dockBehindBlur = -4) }
        assertEquals(HomeBehind.MAX, DockBehind.dim(wild))
        assertEquals(0, DockBehind.blur(wild))
    }

    @Test
    fun `the window's blur is all of it at the whole amount`() {
        assertEquals(0, HomeBehind.windowStrength(0))
        assertEquals(Pref.BG_BLUR_MAX / 2, HomeBehind.windowStrength(50))
        assertEquals(Pref.BG_BLUR_MAX, HomeBehind.windowStrength(HomeBehind.MAX))
    }

    @Test
    fun `a bar goes back to where the choice put it, the choice to a new dock's`() {
        val both = fresh.withDock { copy(dockBehindDim = 15, dockBehindBlur = 80) }
        val bars = DockBehind.defaults(both, fresh)
        assertEquals(40, DockBehind.dim(bars))
        assertEquals(FolderBehindEffect.START_BLUR, DockBehind.blur(bars))
        assertEquals(fresh, DockBehind.setFrom(both, fresh))
        val darker = fresh.withDock { copy(dockBehindDim = 90) }
        assertEquals(fresh, DockBehind.defaults(darker, fresh))
    }

    @Test
    fun `both amounts are stored in one go`() {
        val changed = fresh.withDock { copy(dockBehindDim = 20, dockBehindBlur = 60) }
        assertEquals(
            listOf(Pref.dockBehindDim to 20, Pref.dockBehindBlur to 60),
            DockBehind.writes(changed).map { it.spec to it.value }
        )
    }
}
