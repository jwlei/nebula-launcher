package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockPillTest {

    @Test
    fun roundBottomCornersStayRoundAtTheEdge() {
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
        val full = applied(twenty, DockPill.cornerWrites(twenty, DockPill.FULL_DP))
        assertEquals(DockPill.FULL_DP, DockPill.cornerDp(full))
        // A square dock from before becomes a rounded one at the radius picked.
        val square = LauncherPrefs(dockBgStyle = DockBgStyle.SQUARE)
        assertEquals(DockBgStyle.ROUNDED, applied(square, DockPill.cornerWrites(square, 8)).dockBgStyle)
    }

    // The bar set the bottom corners too once: Full was round all the way,
    // one step less square at the bottom edge. They are a setting apart now,
    // and stay as set from one end of the bar to the other.
    @Test
    fun theBarLeavesTheBottomCornersAsTheyAreSet() {
        val atEdge = DockShape.Edges(behindNav = false, fullBleed = true)
        for (round in listOf(true, false)) {
            var dock = LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgPill = round)
            for (dp in listOf(DockPill.FULL_DP, DockPill.FULL_DP - 1, 0, 20, DockPill.FULL_DP)) {
                dock = applied(dock, DockPill.cornerWrites(dock, dp))
                assertEquals("round $round at $dp", dp, DockPill.cornerDp(dock))
                assertEquals("round $round at $dp", round, dock.dockBgPill)
            }
            val twenty = applied(dock, DockPill.cornerWrites(dock, 20))
            val bottom = if (round) 20f else 0f
            assertArrayEquals(
                floatArrayOf(20f, 20f, bottom, bottom),
                DockShape.radii(twenty, atEdge, ScreenCorners.NONE, DockShape.radiusDp(twenty, atEdge).toFloat()),
                0f
            )
        }
    }

    // Round bottom corners keeps the radius the bar shows, each way, also
    // from a pill of before with an old background radius under it.
    @Test
    fun settingTheBottomCornersKeepsTheRadius() {
        val square = LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgRadius = 22)
        val round = applied(square, DockPill.bottomWrites(square, true))
        assertTrue(round.dockBgPill)
        assertEquals(22, DockPill.cornerDp(round))
        val back = applied(round, DockPill.bottomWrites(round, false))
        assertFalse(back.dockBgPill)
        assertEquals(22, DockPill.cornerDp(back))

        val pill = LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgPill = true, dockBgRadius = 14)
        val squared = applied(pill, DockPill.bottomWrites(pill, false))
        assertFalse(squared.dockBgPill)
        assertEquals(DockPill.FULL_DP, DockPill.cornerDp(squared))
    }

    // Full is half the dock's height all round: over a square bottom that
    // would be an arch, so it is the corner the pill has on one row.
    @Test
    fun fullOverASquareBottomIsACorner() {
        val full = LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgRadius = DockPill.FULL_DP)
        assertEquals(DockPill.FULL_DP, DockPill.radiusDp(full, squareBottom = true))
        assertTrue(DockPill.radiusDp(full) > DockPill.FULL_DP)
        assertEquals(DockPill.radiusDp(full), DockPill.radiusDp(full.copy(dockBgPill = true)))
        assertEquals(20, DockPill.radiusDp(full.copy(dockBgRadius = 20), squareBottom = true))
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
