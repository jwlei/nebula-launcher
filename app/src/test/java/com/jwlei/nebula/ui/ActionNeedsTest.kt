package com.jwlei.nebula.ui

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.FeedPrefs
import com.jwlei.nebula.data.GesturePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LockMethod
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withFeed
import com.jwlei.nebula.data.withGestures
import com.jwlei.nebula.gesture.GestureAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// What the action picker says under an action that would do nothing now.
class ActionNeedsTest {

    private val prefs = LauncherPrefs(
        feed = FeedPrefs(feedEnabled = true), dock = DockPrefs(dockEnabled = true),
        gestures = GesturePrefs(lockMethod = LockMethod.ACCESSIBILITY)
    )

    private fun missing(action: GestureAction, prefs: LauncherPrefs = this.prefs, serviceOn: Boolean = false) =
        ActionNeeds.missing(action, prefs, serviceOn)

    @Test
    fun theServicesActionsSayTheyNeedItUntilItIsOn() {
        val five = listOf(
            GestureAction.LOCK_SCREEN, GestureAction.RECENTS, GestureAction.QUICK_SETTINGS,
            GestureAction.SCREENSHOT, GestureAction.POWER_MENU
        )
        for (action in five) {
            assertEquals(action.name, R.string.gestures_need_accessibility, missing(action))
            assertNull(action.name, missing(action, serviceOn = true))
        }
    }

    @Test
    fun lockingAnotherWayNeedsNoService() {
        assertNull(missing(GestureAction.LOCK_SCREEN, prefs.withGestures {
            copy(lockMethod = LockMethod.DEVICE_ADMIN)
        }))
        assertNull(missing(GestureAction.LOCK_SCREEN, prefs.withGestures { copy(lockMethod = LockMethod.ROOT) }))
    }

    @Test
    fun expandingTheDockSaysWhenTheDockIsOffOrDoesNotExpand() {
        assertEquals(R.string.action_dock_no_expand, missing(GestureAction.EXPAND_DOCK))
        val expands = prefs.withDock { copy(dockRows = 1, dockExpandable = true, dockExpandedRows = 3) }
        assertNull(missing(GestureAction.EXPAND_DOCK, expands))
        assertEquals(
            R.string.dock_expandable_all_rows,
            missing(GestureAction.EXPAND_DOCK, expands.withDock { copy(dockRows = 5, dockExpandedRows = 5) })
        )
        assertEquals(
            R.string.action_dock_is_off,
            missing(GestureAction.EXPAND_DOCK, expands.withDock { copy(dockEnabled = false) })
        )
    }

    @Test
    fun theFeedAndTheDockSayWhenTheyAreOff() {
        assertNull(missing(GestureAction.OPEN_FEED))
        assertNull(missing(GestureAction.TOGGLE_DOCK))
        assertEquals(R.string.action_feed_is_off, missing(GestureAction.OPEN_FEED, prefs.withFeed {
            copy(feedEnabled = false)
        }))
        assertEquals(R.string.action_dock_is_off, missing(GestureAction.TOGGLE_DOCK, prefs.withDock {
            copy(dockEnabled = false)
        }))
    }

    @Test
    fun anActionThatNeedsNothingSaysNothing() {
        assertNull(missing(GestureAction.OPEN_DRAWER))
        assertNull(missing(GestureAction.FLASHLIGHT))
    }
}
