package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The open choreography is a set of curves over progress. What matters is
// that both rest states are clean (nothing left half faded or shifted once
// the drawer is open or closed) and the desktop and content fade in one
// direction between them.
class DrawerOpenCurveTest {
    private val steps = (0..100).map { it / 100f }
    private val half = 0.5f

    @Test
    fun keyboardTracksTheDrawerAfterTheFirstQuarterInBothDirections() {
        val positions = listOf(
            -0.1f to 0f, 0f to 0f, 0.24f to 0f, 0.25f to 0f,
            0.4375f to 0.25f, 0.625f to 0.5f, 0.8125f to 0.75f, 1f to 1f, 1.1f to 1f
        )
        for ((drawer, keyboard) in positions + positions.asReversed()) {
            assertEquals(keyboard, DrawerOpenCurve.keyboardProgress(drawer), 0f)
        }
    }

    @Test
    fun restStatesAreClean() {
        assertEquals(1f, DrawerOpenCurve.homeAlpha(0f), 0f)
        assertEquals(0f, DrawerOpenCurve.homeAlpha(1f), 0f)
        assertEquals(0f, DrawerOpenCurve.homeShift(0f), 0f)
        assertEquals(0f, DrawerOpenCurve.homeShift(1f), 0f)
        assertEquals(0f, DrawerOpenCurve.contentAlpha(0f), 0f)
        assertEquals(1f, DrawerOpenCurve.contentAlpha(1f), 0f)
        assertEquals(0f, DrawerOpenCurve.scrimAlpha(0f), 0f)
        assertEquals(half, DrawerOpenCurve.scrimAlpha(1f), 0f)
    }

    @Test
    fun outOfRangeProgressClampsToTheRestStates() {
        assertEquals(1f, DrawerOpenCurve.homeAlpha(-0.5f), 0f)
        assertEquals(0f, DrawerOpenCurve.homeAlpha(1.5f), 0f)
        assertEquals(0f, DrawerOpenCurve.homeShift(-0.5f), 0f)
        assertEquals(0f, DrawerOpenCurve.homeShift(1.5f), 0f)
        assertEquals(0f, DrawerOpenCurve.contentAlpha(-1f), 0f)
        assertEquals(1f, DrawerOpenCurve.contentAlpha(2f), 0f)
        assertEquals(0f, DrawerOpenCurve.scrimAlpha(-1f), 0f)
        assertEquals(half, DrawerOpenCurve.scrimAlpha(2f), 0f)
    }

    @Test
    fun dimIsAsDarkAsItIsSet() {
        // Wallpaper dim: none at 0 (reported on Reddit as a tint that never
        // goes), the wallpaper black at 100, and by default the half it
        // always was.
        assertEquals(0f, DrawerOpenCurve.scrimAlpha(1f, dim = 0), 0f)
        assertEquals(0.25f, DrawerOpenCurve.scrimAlpha(1f, dim = 25), 0f)
        assertEquals(1f, DrawerOpenCurve.scrimAlpha(1f, dim = 100), 0f)
        assertEquals(1f, DrawerOpenCurve.scrimAlpha(1f, dim = 140), 0f)
        assertEquals(half, DrawerOpenCurve.scrimAlpha(1f, dim = LauncherPrefs().drawerBgDim), 0f)
    }

    @Test
    fun desktopIsGoneBeforeContentArrives() {
        // The sheet never shows its content over a still-visible desktop.
        assertTrue(DrawerOpenCurve.HOME_FADE_END <= DrawerOpenCurve.CONTENT_FADE_START)
        assertEquals(0f, DrawerOpenCurve.homeAlpha(DrawerOpenCurve.HOME_FADE_END), 0f)
        assertEquals(0f, DrawerOpenCurve.contentAlpha(DrawerOpenCurve.CONTENT_FADE_START), 0f)
    }

    @Test
    fun desktopFadesFasterThanLinearAtFirst() {
        // About a quarter of the desktop drops in the first 5% of travel.
        assertTrue(DrawerOpenCurve.homeAlpha(DrawerOpenCurve.HOME_FADE_END * 0.15f) < 0.85f)
    }

    @Test
    fun theDrawerStaysDimmedOnceOpenAndSearchHoldsTheDimWhileItCloses() {
        // Nebula: Wallpaper dim stays behind the open drawer, where upstream
        // lets it go once the apps are in.
        assertTrue(DrawerOpenCurve.scrimAlpha(0.2f) > 0f)
        for (p in steps) {
            assertEquals(half, DrawerOpenCurve.scrimAlpha(p, searchHold = 1f), 0f)
            assertEquals(half, DrawerOpenCurve.scrimAlpha(1f, searchHold = p), 0f)
            assertEquals(DrawerOpenCurve.scrimAlpha(p), DrawerOpenCurve.scrimAlpha(0f, searchHold = p), 0f)
        }
        steps.zipWithNext { a, b ->
            assertTrue(DrawerOpenCurve.scrimAlpha(b) >= DrawerOpenCurve.scrimAlpha(a))
        }
    }

    @Test
    fun desktopAndContentFadeOneWay() {
        steps.zipWithNext { a, b ->
            assertTrue(DrawerOpenCurve.homeAlpha(b) <= DrawerOpenCurve.homeAlpha(a))
            assertTrue(DrawerOpenCurve.contentAlpha(b) >= DrawerOpenCurve.contentAlpha(a))
        }
    }

    @Test
    fun desktopDriftsOnlyWhileItCanBeSeen() {
        // Up with the finger until it has faded, then back to rest unseen.
        val peak = DrawerOpenCurve.homeShift(DrawerOpenCurve.HOME_FADE_END)
        assertTrue(peak > 0f)
        steps.forEach { p ->
            val shift = DrawerOpenCurve.homeShift(p)
            assertTrue(shift <= peak)
            if (p > DrawerOpenCurve.HOME_FADE_END && shift > 0f) {
                assertEquals(0f, DrawerOpenCurve.homeAlpha(p), 0f)
            }
        }
    }
}
