package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.IconPrefs
import com.jwlei.nebula.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

// The drawer's column count, which the drawer, its search tiles and their
// settings previews all take from DrawerColumns.
class DrawerColumnsTest {

    // A 412dp phone at 2.625x, in portrait and on its side.
    private val phone = DrawerColumns.Window(1080, 1080, 2.625f, wide = false, landscape = false)
    private val phoneSideways = DrawerColumns.Window(2340, 1080, 2.625f, wide = false, landscape = true)

    @Test
    fun autoFitsAsManyCellsAsTheWidthHolds() {
        // 1080 / (72dp * 2.625 = 189px) = 5.
        assertEquals(5, DrawerColumns.count(LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 0)), phone))
    }

    @Test
    fun autoCellsGrowWithTheIcon() {
        val big = LauncherPrefs(
            drawer = DrawerPrefs(drawerColumns = 0, drawerMatchDesktop = false, drawerIconScale = 1.5f)
        )
        // 1080 / 283px = 3.
        assertEquals(3, DrawerColumns.count(big, phone))
        val small = LauncherPrefs(
            drawer = DrawerPrefs(drawerColumns = 0, drawerMatchDesktop = false, drawerIconScale = 0.7f)
        )
        // Smaller icons never make the cell narrower than its floor.
        assertEquals(5, DrawerColumns.count(small, phone))
    }

    @Test
    fun autoFollowsTheDesktopsSizeWhileMatching() {
        val prefs = LauncherPrefs(
            drawer = DrawerPrefs(
                drawerColumns = 0,
                drawerMatchDesktop = true,
                drawerIconScale = 1f
            ),
            icons = IconPrefs(
                iconScale = 1.5f
            )
        )
        assertEquals(3, DrawerColumns.count(prefs, phone))
    }

    @Test
    fun aTabletStartsFromAWiderCell() {
        val tablet = DrawerColumns.Window(2560, 1600, 2f, wide = true, landscape = false)
        // 2560 / (96dp * 2 = 192px) = 13; the phone's 72dp cell would give 17.
        assertEquals(13, DrawerColumns.count(LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 0)), tablet))
    }

    @Test
    fun neverFewerThanThreeAuto() {
        val narrow = DrawerColumns.Window(400, 400, 2.625f, wide = false, landscape = false)
        assertEquals(
            DrawerColumns.MIN_AUTO_COLUMNS,
            DrawerColumns.count(LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 0)), narrow)
        )
    }

    @Test
    fun aSetCountIsKeptInPortrait() {
        assertEquals(4, DrawerColumns.count(LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 4)), phone))
    }

    @Test
    fun aSetPortraitCountKeepsItsCellInLandscape() {
        // 1080 / 4 = 270px a cell; 2340 / 270 = 8.67, rounded to 9.
        assertEquals(9, DrawerColumns.count(LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 4)), phoneSideways))
    }

    @Test
    fun aLandscapeCountIsUsedAsItIs() {
        val prefs = LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 4, drawerColumnsLand = 6))
        assertEquals(6, DrawerColumns.count(prefs, phoneSideways))
        assertEquals(4, DrawerColumns.count(prefs, phone))
    }

    @Test
    fun landscapeScalingStopsAtTheCeilingButNeverBelowTheSetCount() {
        val wide = DrawerColumns.Window(6000, 1080, 2.625f, wide = false, landscape = true)
        assertEquals(
            DrawerColumns.MAX_COLUMNS, DrawerColumns.count(LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 4)), wide)
        )
        assertEquals(14, DrawerColumns.count(LauncherPrefs(drawer = DrawerPrefs(drawerColumns = 14)), wide))
    }
}
