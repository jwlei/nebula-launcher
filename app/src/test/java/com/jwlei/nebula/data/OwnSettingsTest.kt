package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnSettingsTest {

    private val own = "com.jwlei.nebula"
    private val settings = LaunchableApp(own, OwnSettings.CLASS_NAME, "Nebula Settings")

    @Test
    fun keepsTheNameItHadAsALauncherEntry() {
        assertEquals("com.jwlei.nebula.SettingsLauncherAlias", OwnSettings.CLASS_NAME)
    }

    @Test
    fun onlyTheLaunchersOwnSettingsIsIt() {
        assertTrue(OwnSettings.isIt(own, OwnSettings.CLASS_NAME, own))
        assertFalse(OwnSettings.isIt(own, "com.jwlei.nebula.LauncherActivity", own))
        assertFalse(OwnSettings.isIt("com.other.app", OwnSettings.CLASS_NAME, own))
        assertFalse(OwnSettings.isIt(null, null, own))
    }

    @Test
    fun theAppListGainsSettings() {
        val apps = listOf(LaunchableApp(own, "com.jwlei.nebula.LauncherActivity", "Nebula Launcher"))
        assertEquals(apps + settings, OwnSettings.addedTo(apps, settings))
    }

    @Test
    fun settingsIsNotListedTwice() {
        // An older system still listing the alias as a launcher entry.
        val apps = listOf(settings.copy(label = "Listed"))
        assertEquals(apps, OwnSettings.addedTo(apps, settings))
    }

    @Test
    fun anotherProfilesCopyDoesNotCount() {
        val apps = listOf(settings.copy(userSerial = 10L))
        assertEquals(apps + settings, OwnSettings.addedTo(apps, settings))
    }
}
