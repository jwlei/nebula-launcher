package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: a private app's shortcuts, activities and notifications are behind
// the lock as the app is (PackageLock.locks).
class PackageLockTest {

    private val prefs = LauncherPrefs(lockedApps = setOf("0/org.chat/org.chat.Main", "10/org.bank/org.bank.Home"))

    @Test
    fun aPackageWithAPrivateAppIsLocked() {
        assertTrue(PackageLock.locks(prefs, 0, "org.chat"))
    }

    @Test
    fun theSamePackageInAnotherProfileIsNot() {
        assertFalse(PackageLock.locks(prefs, 10, "org.chat"))
        assertTrue(PackageLock.locks(prefs, 10, "org.bank"))
    }

    @Test
    fun aPackageWhoseNameOnlyStartsTheSameIsNot() {
        assertFalse(PackageLock.locks(prefs, 0, "org.chat.lite"))
        assertFalse(PackageLock.locks(prefs, 0, "org.cha"))
    }

    @Test
    fun noPackageIsNeverLocked() {
        assertFalse(PackageLock.locks(prefs, 0, null))
        assertFalse(PackageLock.locks(LauncherPrefs(), 0, "org.chat"))
    }
}
