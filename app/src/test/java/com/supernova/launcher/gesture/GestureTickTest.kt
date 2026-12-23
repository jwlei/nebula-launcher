package com.supernova.launcher.gesture

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: a home gesture that does something ticks, by the drawer swipe's
// switch (GestureTick, #6).
class GestureTickTest {

    private val on = LauncherPrefs(drawerSwipeHaptic = true, swipeDownHaptic = true)
    private val app = GestureBinding(GestureAction.LAUNCH_APP, "com.example/com.example.Main@0", "Example")
    private val shortcut = GestureBinding(GestureAction.LAUNCH_SHORTCUT, "com.example|compose@0", "Compose")
    private val shade = GestureBinding(GestureAction.EXPAND_NOTIFICATIONS)

    @Test
    fun `any gesture that opens an app or a shortcut ticks`() {
        for (gesture in Gesture.entries) {
            assertTrue("$gesture, app", GestureTick.ticks(gesture, app, on))
            assertTrue("$gesture, shortcut", GestureTick.ticks(gesture, shortcut, on))
        }
    }

    @Test
    fun `every launcher action a gesture can be set to ticks`() {
        val silent = GestureDefaults.pickerActions.filterNot { action ->
            GestureTick.ticks(Gesture.DOUBLE_TAP, GestureBinding(action, payload = "0"), on)
        }
        assertEquals(emptyList<GestureAction>(), silent)
    }

    @Test
    fun `with the drawer swipe's switch off none of them ticks`() {
        val off = on.copy(drawerSwipeHaptic = false)
        assertFalse(GestureTick.ticks(Gesture.SWIPE_RIGHT, app, off))
        assertFalse(GestureTick.ticks(Gesture.SWIPE_DOWN, app, off))
        assertFalse(GestureTick.ticks(Gesture.SWIPE_RIGHT, shortcut, off))
        assertFalse(GestureTick.ticks(Gesture.DOUBLE_TAP, GestureBinding(GestureAction.OPEN_DRAWER), off))
    }

    // It had a tick before the others did, and a switch for it.
    @Test
    fun `a swipe down to the notifications keeps to its own switch`() {
        assertTrue(GestureTick.ticks(Gesture.SWIPE_DOWN, shade, on.copy(drawerSwipeHaptic = false)))
        assertFalse(GestureTick.ticks(Gesture.SWIPE_DOWN, shade, on.copy(swipeDownHaptic = false)))
        // Another gesture that opens them is one like any other.
        assertTrue(GestureTick.ticks(Gesture.TWO_FINGER_SWIPE_DOWN, shade, on.copy(swipeDownHaptic = false)))
    }

    @Test
    fun `a gesture that does nothing never ticks`() {
        for (bound in listOf(
            GestureBinding(GestureAction.NONE),
            GestureBinding(GestureAction.LAUNCH_FOLDER_ITEM, "0"),
            GestureBinding(GestureAction.LAUNCH_APP),
            GestureBinding(GestureAction.SEARCH_QUERY, " ")
        )) {
            assertFalse("$bound", GestureTick.ticks(Gesture.SWIPE_LEFT, bound, on))
        }
    }
}
