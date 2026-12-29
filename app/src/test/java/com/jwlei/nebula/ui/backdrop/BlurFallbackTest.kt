package com.jwlei.nebula.ui.backdrop

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.ui.theme.SurfaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurFallbackTest {

    private val blurred = LauncherPrefs()
        .withMenu { copy(popupBgBlur = 96) }
        .withFolders { copy(folderBgBlur = 160) }
        .withDock { copy(dockBgBlur = 96) }
        .withHome { copy(homeBgBlur = 96) }

    @Test
    fun aMenuAndAFolderThatCannotBlurAreFloored() {
        val floored = BlurFallback.floored(blurred, canBlur = false)
        assertTrue(SurfaceId.POPUP in floored)
        assertTrue(SurfaceId.FOLDER in floored)
    }

    @Test
    fun surfacesOnTheWallpaperAloneKeepTheirOpacity() {
        val floored = BlurFallback.floored(blurred, canBlur = false)
        assertTrue(SurfaceId.DOCK !in floored)
        assertTrue(SurfaceId.HOME !in floored)
    }

    @Test
    fun nothingIsFlooredWhileTheBlurDraws() {
        assertEquals(emptySet<SurfaceId>(), BlurFallback.floored(blurred, canBlur = true))
    }

    @Test
    fun aSurfaceWithNoBlurAskedKeepsItsOpacity() {
        assertEquals(emptySet<SurfaceId>(), BlurFallback.floored(LauncherPrefs(), canBlur = false))
    }

    // The search window wears the drawer's colour over the home screen's
    // icons: floored where the drawer's blur can't draw, the drawer not.
    @Test
    fun theSearchWindowIsFlooredWhereTheDrawersBlurCannotDraw() {
        val drawerBlurs = LauncherPrefs().withDrawer { copy(drawerBgBlur = 96) }
        assertTrue(BlurFallback.searchFloored(drawerBlurs, canBlur = false))
        assertTrue(SurfaceId.DRAWER !in BlurFallback.floored(drawerBlurs, canBlur = false))
    }

    @Test
    fun theSearchWindowKeepsItsOpacityWhileTheBlurDrawsOrIsOff() {
        assertFalse(BlurFallback.searchFloored(LauncherPrefs().withDrawer { copy(drawerBgBlur = 96) }, canBlur = true))
        assertFalse(BlurFallback.searchFloored(LauncherPrefs().withDrawer { copy(drawerBgBlur = 0) }, canBlur = false))
    }

    @Test
    fun aThinSurfaceIsRaisedToTheFloor() {
        assertEquals(BlurFallback.FLOOR, BlurFallback.alpha(0.6f, 0xFF000000.toInt(), floored = true))
        // No opacity in its style: its colour's own counts.
        assertEquals(BlurFallback.FLOOR, BlurFallback.alpha(null, 0x40FFFFFF, floored = true))
    }

    @Test
    fun aDenseSurfaceIsLeftAsItIs() {
        assertEquals(0.95f, BlurFallback.alpha(0.95f, 0, floored = true))
        assertNull(BlurFallback.alpha(null, 0xFFFFFFFF.toInt(), floored = true))
    }

    @Test
    fun aSurfaceNotFlooredIsLeftAsItIs() {
        assertEquals(0.2f, BlurFallback.alpha(0.2f, 0, floored = false))
        assertNull(BlurFallback.alpha(null, 0x40FFFFFF, floored = false))
    }
}
