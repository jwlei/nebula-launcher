package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.DockBgStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class SampleCornersTest {

    @Test
    fun aBarIsAsRoundForItsHeightAsTheRealOne() {
        // The real bar's full radius is a pill: so is the sample's.
        assertEquals(22f, SampleCorners.barDp(DesktopSearchBarConfig.MAX_RADIUS, 44f), DELTA)
        assertEquals(11f, SampleCorners.barDp(DesktopSearchBarConfig.MAX_RADIUS / 2, 44f), DELTA)
        assertEquals(0f, SampleCorners.barDp(0, 44f), DELTA)
        // Past the bar's end it is still a pill.
        assertEquals(22f, SampleCorners.barDp(DesktopSearchBarConfig.MAX_RADIUS * 3, 44f), DELTA)
    }

    @Test
    fun aDockScalesItsRadiusAndStopsAtAPill() {
        val rounded = LauncherPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgPill = false, dockBgRadius = 20)
        assertEquals(16f, SampleCorners.dockDp(rounded, 64f), DELTA)
        val pill = rounded.copy(dockBgPill = true)
        assertEquals(32f, SampleCorners.dockDp(pill, 64f), DELTA)
        assertEquals(0f, SampleCorners.dockDp(rounded.copy(dockBgStyle = DockBgStyle.SQUARE), 64f), DELTA)
    }

    private companion object {
        const val DELTA = 0.001f
    }
}
