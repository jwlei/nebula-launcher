package com.jwlei.nebula.data

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import com.jwlei.nebula.onboarding.UpdateGuide
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// When the "Finish updating" guide comes up: once, on an install that crosses
// the update that renamed Nebula's classes.
class UsageRenamedTest {

    private fun start(stored: Preferences, listed: Set<String> = emptySet()): Preferences = runBlocking {
        val renamed = usageRenamed { listed }
        if (renamed.shouldMigrate(stored)) renamed.migrate(stored) else stored
    }

    private fun isDue(usage: Preferences, setUp: Boolean = true) =
        UpdateGuide.isDue(usage[UsageKeys.updatedAcrossRename] == true, setUp, usage[UsageKeys.updateGuide])

    private val inUse = preferencesOf(
        UsageKeys.launchCounts to setOf("0/com.jwlei.nebula/com.supernova.launcher.SettingsLauncherAlias=4")
    )

    @Test
    fun anInstallInUseIsToldOnce() {
        val updated = start(inUse)
        assertTrue(isDue(updated))
        assertEquals(
            setOf("0/com.jwlei.nebula/com.jwlei.nebula.SettingsLauncherAlias=4"), updated[UsageKeys.launchCounts]
        )
        val finished = updated.toMutablePreferences()
            .apply { this[UsageKeys.updateGuide] = UpdateGuide.FINISHED }.toPreferences()
        assertFalse(isDue(finished))
        assertEquals(finished, start(finished))
    }

    // The phone restarts, and Android's lists are empty: what they said stays.
    @Test
    fun whatAndroidHadAllowedIsNotedOnce() {
        val listed = setOf(OldGrants.ACCESSIBILITY)
        val updated = start(inUse, listed)
        assertEquals(listed, updated[UsageKeys.oldGrants])
        assertEquals(listed, start(updated)[UsageKeys.oldGrants])
        assertNull(start(emptyPreferences(), listed)[UsageKeys.oldGrants])
    }

    // Killed before the write: it is worked out again, the same.
    @Test
    fun aStartCutShortIsToldAllTheSame() {
        assertEquals(start(inUse), start(inUse))
        assertTrue(isDue(start(start(inUse))))
    }

    @Test
    fun aFreshInstallIsNot() {
        val fresh = start(emptyPreferences())
        assertNull(fresh[UsageKeys.updatedAcrossRename])
        // In use from here on, and started many times: still not.
        val later = fresh.toMutablePreferences()
            .apply { this[UsageKeys.dockPageState] = 1 }.toPreferences()
        assertFalse(isDue(start(later)))
    }

    // A new phone: Android brings the settings, not this store.
    @Test
    fun aRestoreOnANewPhoneIsNot() = assertFalse(isDue(start(emptyPreferences())))
}
