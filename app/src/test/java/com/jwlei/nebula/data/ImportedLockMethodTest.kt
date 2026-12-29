package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Test

// Nebula: Root is picked by hand alone, never by default or by a backup.
class ImportedLockMethodTest {

    private fun prefs(method: LockMethod) = LauncherPrefs(gestures = GesturePrefs(lockMethod = method))

    private fun imported(from: LockMethod, here: LockMethod) =
        ImportedLockMethod.applied(prefs(from), prefs(here)).gestures.lockMethod

    @Test
    fun rootIsNotTheDefault() {
        assertEquals(LockMethod.ACCESSIBILITY, LauncherPrefs().gestures.lockMethod)
    }

    @Test
    fun aBackupDoesNotTurnRootOn() {
        assertEquals(LockMethod.ACCESSIBILITY, imported(LockMethod.ROOT, here = LockMethod.ACCESSIBILITY))
        assertEquals(LockMethod.ACCESSIBILITY, imported(LockMethod.ROOT, here = LockMethod.DEVICE_ADMIN))
    }

    @Test
    fun rootInUseHereStays() {
        assertEquals(LockMethod.ROOT, imported(LockMethod.ROOT, here = LockMethod.ROOT))
    }

    @Test
    fun theOtherMethodsComeAsTheyWere() {
        assertEquals(LockMethod.DEVICE_ADMIN, imported(LockMethod.DEVICE_ADMIN, here = LockMethod.ACCESSIBILITY))
        assertEquals(LockMethod.ACCESSIBILITY, imported(LockMethod.ACCESSIBILITY, here = LockMethod.ROOT))
    }
}
