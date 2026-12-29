package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.GesturePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LockMethod
import com.jwlei.nebula.data.withGestures
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import org.junit.Assert.assertEquals
import org.junit.Test

// The accessibility warning names the gestures that wait on the service.
class GestureServiceRowTest {

    private val lock = GestureBinding(GestureAction.LOCK_SCREEN)
    private val prefs = LauncherPrefs(
        gestures = GesturePrefs(
            gestureBindings = setOf(GestureDefaults.encode(Gesture.DOUBLE_TAP, lock)),
            homeButtonAction = GestureDefaults.encodeBinding(GestureBinding(GestureAction.RECENTS)),
            lockMethod = LockMethod.ACCESSIBILITY
        )
    )
    private val swipeLocks = LauncherPrefs(
        gestures = GesturePrefs(
            gestureBindings = setOf(GestureDefaults.encode(Gesture.SWIPE_RIGHT, lock)),
            lockMethod = LockMethod.ACCESSIBILITY
        )
    )

    @Test
    fun itNamesTheGesturesAndTheHomeButtonLast() =
        assertEquals(listOf(R.string.gesture_double_tap, R.string.group_home_button), GestureServiceRow.waiting(prefs))

    @Test
    fun aGestureThatLocksAnotherWayIsNotNamed() {
        val byAdmin = prefs.withGestures { copy(lockMethod = LockMethod.DEVICE_ADMIN) }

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
