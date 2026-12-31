package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.DockBgStyle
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
        val rounded = LauncherPrefs(
            dock = DockPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockBgPill = false, dockBgRadius = 20)
        )
        assertEquals(16f, SampleCorners.dockDp(rounded, 64f), DELTA)
        val pill = rounded.withDock { copy(dockBgPill = true) }
        assertEquals(32f, SampleCorners.dockDp(pill, 64f), DELTA)
        assertEquals(0f, SampleCorners.dockDp(rounded.withDock { copy(dockBgStyle = DockBgStyle.SQUARE) }, 64f), DELTA)
    }

    private companion object {
        const val DELTA = 0.001f
    }
}
