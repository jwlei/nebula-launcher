package com.supernova.launcher.ui

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.LockMethod
import com.supernova.launcher.gesture.GestureAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// What the action picker says under an action that would do nothing now.
class ActionNeedsTest {

    private val prefs = LauncherPrefs(feedEnabled = true, dockEnabled = true, lockMethod = LockMethod.ACCESSIBILITY)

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
        assertNull(missing(GestureAction.LOCK_SCREEN, prefs.copy(lockMethod = LockMethod.DEVICE_ADMIN)))
        assertNull(missing(GestureAction.LOCK_SCREEN, prefs.copy(lockMethod = LockMethod.ROOT)))
    }

    @Test
    fun theFeedAndTheDockSayWhenTheyAreOff() {
        assertNull(missing(GestureAction.OPEN_FEED))
        assertNull(missing(GestureAction.TOGGLE_DOCK))
        assertEquals(R.string.action_feed_is_off, missing(GestureAction.OPEN_FEED, prefs.copy(feedEnabled = false)))
        assertEquals(R.string.action_dock_is_off, missing(GestureAction.TOGGLE_DOCK, prefs.copy(dockEnabled = false)))
    }

    @Test
    fun anActionThatNeedsNothingSaysNothing() {
        assertNull(missing(GestureAction.OPEN_DRAWER))
        assertNull(missing(GestureAction.FLASHLIGHT))
    }
}
