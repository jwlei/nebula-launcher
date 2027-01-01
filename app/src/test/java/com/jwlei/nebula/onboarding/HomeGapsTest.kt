package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.DockPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

// The grid in the home screen's preview ends where BottomChrome ends it.
class HomeGapsTest {

    private val dock = DockPrefs(dockEnabled = true, dockOverlay = false)

    private fun floor(dock: DockPrefs, lowBar: Boolean = false) =
        HomeGaps.gridFloor(dock, lowBar, foot = 200, nav = 290, arrow = 16)

    @Test
    fun theGridStandsOnWhatIsAtTheFoot() {
        assertEquals(184, floor(dock))
        assertEquals(200, floor(dock.copy(dockEnabled = false), lowBar = true))
    }

    @Test
    fun itRunsUnderAnOverlayDockAndTheBarWithIt() {
        assertEquals(290, floor(dock.copy(dockOverlay = true)))
        assertEquals(290, floor(dock.copy(dockOverlay = true), lowBar = true))
    }

    @Test
    fun withNothingThereItRunsDownToTheNavigationBar() {
        assertEquals(290, floor(dock.copy(dockEnabled = false)))
        assertEquals(290, floor(dock.copy(dockEnabled = false, dockOverlay = true)))
    }
}
