package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockPillTest {

    @Test
    fun aPillKeepsItsBottomCornersRoundAtTheEdge() {
        assertTrue(DockPill.squareBottom(LauncherPrefs(dockBgPill = false), toBottomEdge = true))
        assertFalse(DockPill.squareBottom(LauncherPrefs(dockBgPill = true), toBottomEdge = true))
        assertFalse(DockPill.squareBottom(LauncherPrefs(dockBgPill = false), toBottomEdge = false))
    }

    @Test
    fun negativePaddingTakesFromTheBackgroundsRoomButNoFurther() {
        // 8 px of room, density 1.
        assertEquals(12, DockPill.paddingPx(4, 8, 1f))
        assertEquals(2, DockPill.paddingPx(-6, 8, 1f))
        assertEquals(0, DockPill.paddingPx(-16, 8, 1f))
    }

    @Test
    fun aPillTakesARadiusOfItsOwnAndLeavesTheOther() {
        val pill = LauncherPrefs(dockBgPill = true, dockBgRadius = 14)
        assertEquals(DockPill.FULL_DP, DockPill.ownRadiusDp(pill))

        val set = DockPill.withRadius(pill, 30)
        assertEquals(30, DockPill.radiusDp(set))
        assertEquals(14, DockPill.radiusDp(set.copy(dockBgPill = false)))

        // The bar's end is fully round again, with nothing kept.
        assertEquals(pill, DockPill.withRadius(set, DockPill.FULL_DP))
    }

    @Test
    fun thePillOutreachesAnyRadiusSetting() {
        val pill = DockPill.radiusDp(LauncherPrefs(dockBgPill = true, dockBgRadius = 24))
        assertTrue(pill > 24)
        assertEquals(24, DockPill.radiusDp(LauncherPrefs(dockBgRadius = 24)))
    }
}
