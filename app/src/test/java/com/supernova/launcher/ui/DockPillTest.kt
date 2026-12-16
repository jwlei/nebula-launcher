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

    // H1: one Corner radius, read from what was kept before.
    @Test
    fun theCornerRadiusReadsWhatEachOldSettingDrew() {
        val pill = LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgPill = true)
        assertEquals(DockPill.FULL_DP, DockPill.cornerDp(pill))
        val ownPill = DockPill.withRadius(LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgPill = true), 18)
        assertEquals(18, DockPill.cornerDp(ownPill))
        assertEquals(0, DockPill.cornerDp(LauncherPrefs(dockBgStyle = DockBgStyle.SQUARE, dockBgRadius = 14)))
        assertEquals(14, DockPill.cornerDp(LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgRadius = 14)))
    }

    @Test
    fun movingTheBarDrawsWhatItSays() {
        val pill = DockPill.withRadius(LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgPill = true), 18)
        val twenty = applied(pill, DockPill.cornerWrites(pill, 20))
        assertEquals(20, DockPill.radiusDp(twenty))
        assertEquals(20, DockPill.cornerDp(twenty))
        assertFalse(twenty.dockBgPill)
        val full = applied(twenty, DockPill.cornerWrites(twenty, DockPill.FULL_DP))
        assertTrue(full.dockBgPill)
        assertEquals(DockPill.FULL_DP, DockPill.cornerDp(full))
        // A square dock from before becomes a rounded one at the radius picked.
        val square = LauncherPrefs(dockBgStyle = DockBgStyle.SQUARE)
        assertEquals(DockBgStyle.ROUNDED, applied(square, DockPill.cornerWrites(square, 8)).dockBgStyle)
    }

    @Test
    fun theDrawerDocksBarEndsAtThePillToo() {
        val dock = com.supernova.launcher.data.DrawerDock(pill = false, radiusDp = 10)
        val corner = com.supernova.launcher.ui.settings.DrawerDockCorner
        assertEquals(10, corner.of(dock))
        val full = corner.with(dock, com.supernova.launcher.ui.settings.DrawerDockSettings.RADIUS_FULL)
        assertTrue(full.pill)
        assertEquals(com.supernova.launcher.ui.settings.DrawerDockSettings.RADIUS_FULL, corner.of(full))
        assertEquals(10, full.radiusDp)
        assertEquals(6, corner.with(full, 6).radiusDp)
    }

    private fun applied(prefs: LauncherPrefs, writes: List<com.supernova.launcher.data.PrefWrite<*>>) =
        com.supernova.launcher.data.LauncherPreferences.applied(prefs, writes)
}
