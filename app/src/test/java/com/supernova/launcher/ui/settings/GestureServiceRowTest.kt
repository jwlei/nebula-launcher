package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.LockMethod
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.gesture.GestureDefaults
import org.junit.Assert.assertEquals
import org.junit.Test

// The accessibility warning names the gestures that wait on the service.
class GestureServiceRowTest {

    private val lock = GestureBinding(GestureAction.LOCK_SCREEN)
    private val prefs = LauncherPrefs(
        gestureBindings = setOf(GestureDefaults.encode(Gesture.DOUBLE_TAP, lock)),
        homeButtonAction = GestureDefaults.encodeBinding(GestureBinding(GestureAction.RECENTS)),
        lockMethod = LockMethod.ACCESSIBILITY
    )
    private val swipeLocks = LauncherPrefs(
        gestureBindings = setOf(GestureDefaults.encode(Gesture.SWIPE_RIGHT, lock)),
        lockMethod = LockMethod.ACCESSIBILITY
    )

    @Test
    fun itNamesTheGesturesAndTheHomeButtonLast() =
        assertEquals(listOf(R.string.gesture_double_tap, R.string.group_home_button), GestureServiceRow.waiting(prefs))

    @Test
    fun aGestureThatLocksAnotherWayIsNotNamed() {
        val byAdmin = prefs.copy(lockMethod = LockMethod.DEVICE_ADMIN)

        assertEquals(listOf(R.string.group_home_button), GestureServiceRow.waiting(byAdmin))
    }

    // The home screen's sideways swipes are named by the page they work on.
    @Test
    fun aGestureIsNamedAsItsRowIs() =
        assertEquals(listOf(R.string.gesture_swipe_right_first_page), GestureServiceRow.waiting(swipeLocks))

    // One the feed or Loop home pages takes never locks the screen.
    @Test
    fun aSwipeThatNeverRunsIsNotNamed() =
        assertEquals(emptyList<Int>(), GestureServiceRow.waiting(swipeLocks) { it == Gesture.SWIPE_RIGHT })

    @Test
    fun noneIsNamedWhereNoneNeedsIt() =
        assertEquals(emptyList<Int>(), GestureServiceRow.waiting(LauncherPrefs()))
}
