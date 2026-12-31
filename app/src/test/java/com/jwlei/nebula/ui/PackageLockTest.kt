package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrivacyPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: a private app's shortcuts, activities and notifications are behind
// the lock as the app is (PackageLock.locks).
class PackageLockTest {

    private val prefs = LauncherPrefs(
        privacy = PrivacyPrefs(lockedApps = setOf("0/org.chat/org.chat.Main", "10/org.bank/org.bank.Home"))
    )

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

    // "Search with" names a provider by its package alone.
    @Test
    fun aProviderWhoseAppIsPrivateInAnyProfileIsLeftOut() {
        AppLock.relock()
        assertTrue(PackageLock.hidesProvider(prefs, "org.chat"))
        assertTrue(PackageLock.hidesProvider(prefs, "org.bank"))
        assertFalse(PackageLock.hidesProvider(prefs, "org.chat.lite"))
        assertFalse(PackageLock.hidesProvider(prefs, null))
        assertFalse(PackageLock.hidesProvider(null, "org.chat"))
    }

    // A search row, a bar's button or a device action starts an intent: the
    // app it lands in is the one whose lock is asked.
    @Test
    fun anIntentsTargetIsItsComponentThenItsPackageThenWhatItResolvesTo() {
        assertEquals("org.chat", PackageLock.targetOf("org.chat", "org.other") { "org.resolved" })
        assertEquals("org.other", PackageLock.targetOf(null, "org.other") { "org.resolved" })
        assertEquals("org.resolved", PackageLock.targetOf(null, null) { "org.resolved" })
    }

    @Test
    fun anIntentIsResolvedOnlyWhenItNamesNoApp() {
        var asked = false
        PackageLock.targetOf("org.chat", null) {
            asked = true
            null
        }
        assertFalse(asked)
    }

    // Several apps answer it and Android asks which: no app's lock to ask.
    @Test
    fun theChooserIsNoAppsTarget() {
        assertNull(PackageLock.targetOf(null, null) { "android" })
        assertNull(PackageLock.targetOf(null, null) { null })
    }

    @Test
    fun searchWithLeavesOutAPrivateProvider() {
        AppLock.relock()
        val youtube = com.jwlei.nebula.search.SearchChip.YOUTUBE
        val private = LauncherPrefs(privacy = PrivacyPrefs(lockedApps = setOf("0/${youtube.iconPackage}/app.Main")))
        assertFalse(youtube in SearchMarks.chipsFor(private))
        assertTrue(youtube in SearchMarks.chipsFor(LauncherPrefs()))
    }
}
