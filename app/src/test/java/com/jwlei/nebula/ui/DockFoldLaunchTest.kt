package com.jwlei.nebula.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Home and the expanded dock, on the home screen and from an app opened with
// the dock expanded.
class DockFoldLaunchTest {

    private val fold = DockFold()
    private val launch = DockFoldLaunch(fold, settleMs = 300L)

    private fun expand(closeOnLaunch: Boolean) {
        fold.set(expandable = true, closeOnLaunch = closeOnLaunch)
        fold.on(DockFold.Event.SWIPE_UP)
    }

    @Test
    fun `Home on the home screen folds the dock, and only that`() {
        expand(closeOnLaunch = true)
        assertTrue(launch.home(fromAnotherApp = false, now = 0L))
        assertFalse(fold.expanded)
        assertFalse("nothing left to fold", launch.home(fromAnotherApp = false, now = 0L))
    }

    @Test
    fun `Home in an app opened from a dock that stays expanded comes back to it`() {
        expand(closeOnLaunch = false)
        launch.launched()
        assertFalse(launch.home(fromAnotherApp = true, now = 1000L))
        assertTrue(fold.expanded)
        // A swipe home may send another just after; the next press is on the home screen.
        launch.resumed(1000L)
        assertFalse(launch.home(fromAnotherApp = false, now = 1200L))
        assertTrue(fold.expanded)
        assertTrue(launch.home(fromAnotherApp = false, now = 2000L))
        assertFalse(fold.expanded)
    }

    @Test
    fun `a dock that closes after launching is folded already`() {
        expand(closeOnLaunch = true)
        launch.launched()
        assertFalse(fold.expanded)
        assertFalse(launch.home(fromAnotherApp = true, now = 0L))
    }
}
