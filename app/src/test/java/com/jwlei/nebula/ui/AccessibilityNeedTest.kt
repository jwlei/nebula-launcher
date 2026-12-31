package com.jwlei.nebula.ui

import com.jwlei.nebula.data.GesturePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LockMethod
import com.jwlei.nebula.data.withGestures
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.ui.settings.GestureServiceRow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityNeedTest {
    private fun home(action: GestureAction) = GestureDefaults.encodeBinding(GestureBinding(action))

    // The Gestures page's warning shows while it has anything to name.
    private fun needsService(prefs: LauncherPrefs) = GestureServiceRow.waiting(prefs).isNotEmpty()

    // Home set to lock the screen asks for the accessibility service as a
    // gesture bound to it does (#586), unless device admin or root does the
    // locking (#599).
    @Test
    fun homeButtonLockNeedsTheService() {
        val prefs = LauncherPrefs(gestures = GesturePrefs(homeButtonAction = home(GestureAction.LOCK_SCREEN)))
        assertTrue(needsService(prefs))
        assertFalse(needsService(prefs.withGestures { copy(lockMethod = LockMethod.DEVICE_ADMIN) }))
        assertFalse(needsService(prefs.withGestures { copy(lockMethod = LockMethod.ROOT) }))
        assertFalse(needsService(LauncherPrefs()))
    }

    // Home set to Recent apps or Quick settings needs the service too (#592),
    // whatever the lock method.
    @Test
    fun homeButtonRecentsAndQuickSettingsNeedTheService() {
        for (action in listOf(GestureAction.RECENTS, GestureAction.QUICK_SETTINGS)) {
            val prefs = LauncherPrefs(
                gestures = GesturePrefs(homeButtonAction = home(action), lockMethod = LockMethod.DEVICE_ADMIN)
            )
            assertTrue(needsService(prefs))
        }
    }

    // A double tap bound to Lock screen with Root picked needs no service.
    @Test
    fun rootLockNeedsNoService() {
        val lock = setOf(GestureDefaults.encode(Gesture.DOUBLE_TAP, GestureBinding(GestureAction.LOCK_SCREEN)))
        val prefs = LauncherPrefs(gestures = GesturePrefs(gestureBindings = lock, lockMethod = LockMethod.ROOT))
        assertFalse(needsService(prefs))
        assertTrue(needsService(prefs.withGestures { copy(lockMethod = LockMethod.ACCESSIBILITY) }))
    }
}
