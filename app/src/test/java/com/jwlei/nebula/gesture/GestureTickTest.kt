package com.jwlei.nebula.gesture

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.GesturePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withGestures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: a gesture that does something ticks, by the Gestures page's switch
// (Vibrate on gestures); the swipe up to the drawer and the swipe down to
// the notifications by the switches they had (GestureTick, #6).
class GestureTickTest {

    private val on = LauncherPrefs(
        drawer = DrawerPrefs(drawerSwipeHaptic = true), gestures = GesturePrefs(swipeDownHaptic = true)
    )
    private val silent = DrawerExtras.with(on) { copy(gestureHaptic = false) }
    private val app = GestureBinding(GestureAction.LAUNCH_APP, "com.example/com.example.Main@0", "Example")
    private val shortcut = GestureBinding(GestureAction.LAUNCH_SHORTCUT, "com.example|compose@0", "Compose")
    private val shade = GestureBinding(GestureAction.EXPAND_NOTIFICATIONS)
    private val drawer = GestureBinding(GestureAction.OPEN_DRAWER)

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
    fun `with Vibrate on gestures off none of them ticks, nor an icon's own`() {
        for (gesture in Gesture.entries) {
            assertFalse("$gesture, app", GestureTick.ticks(gesture, app, silent))
            assertFalse("$gesture, shortcut", GestureTick.ticks(gesture, shortcut, silent))
        }
        assertFalse(GestureTick.ticks(Gesture.DOUBLE_TAP, drawer, silent))
        assertFalse(GestureTick.onGestures(silent))
    }

    // It is on for an install whose settings were saved before it was there.
    @Test
    fun `Vibrate on gestures is on until it is turned off`() {
        assertTrue(GestureTick.onGestures(LauncherPrefs()))
        assertTrue(GestureTick.onGestures(LauncherPrefs(drawer = DrawerPrefs(drawerExtras = "{\"locked\":true}"))))
    }

    // The drawer swipe's switch was every gesture's for a while (0.3.6-dev.5).
    @Test
    fun `the drawer swipe's switch is the swipe up to the drawer's alone`() {
        val off = on.withDrawer { copy(drawerSwipeHaptic = false) }
        assertFalse(GestureTick.ticks(Gesture.SWIPE_UP, drawer, off))
        assertTrue(GestureTick.ticks(Gesture.SWIPE_UP, drawer, silent))
        // Another gesture that opens the drawer, and a swipe up that opens
        // something else, are ones like any other.
        assertTrue(GestureTick.ticks(Gesture.DOUBLE_TAP, drawer, off))
        assertTrue(GestureTick.ticks(Gesture.SWIPE_UP, app, off))
        assertFalse(GestureTick.ticks(Gesture.SWIPE_UP, app, silent))
    }

    // It had a tick before the others did, and a switch for it.
    @Test
    fun `a swipe down to the notifications keeps to its own switch`() {
        assertTrue(GestureTick.ticks(Gesture.SWIPE_DOWN, shade, silent))
        assertFalse(GestureTick.ticks(Gesture.SWIPE_DOWN, shade, on.withGestures { copy(swipeDownHaptic = false) }))
        // Another gesture that opens them is one like any other.
        assertTrue(GestureTick.ticks(Gesture.TWO_FINGER_SWIPE_DOWN, shade, on.withGestures {
            copy(swipeDownHaptic = false)
        }))
        assertFalse(GestureTick.ticks(Gesture.TWO_FINGER_SWIPE_DOWN, shade, silent))
    }

    @Test
    fun `a gesture that does nothing never ticks`() {
        for (bound in listOf(
            GestureBinding(GestureAction.NONE),
            GestureBinding(GestureAction.LAUNCH_FOLDER_ITEM, "0"),
            GestureBinding(GestureAction.OPEN_FOLDER),
            GestureBinding(GestureAction.LAUNCH_APP),
            GestureBinding(GestureAction.SEARCH_QUERY, " ")
        )) {
            assertFalse("$bound", GestureTick.ticks(Gesture.SWIPE_LEFT, bound, on))
        }
    }
}
