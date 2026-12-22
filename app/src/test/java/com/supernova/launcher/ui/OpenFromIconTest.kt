package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: the Open from icon switch as it is stored, and which App
// animation it belongs to.
class OpenFromIconTest {

    @Test
    fun itIsOnUntilTurnedOff() {
        assertTrue(OpenFromIcon.isOn(LauncherPrefs()))
        // Stored before the switch came.
        assertTrue(OpenFromIcon.isOn(LauncherPrefs(homeScreens = """{"mode":"LIST"}""")))
        assertFalse(OpenFromIcon.isOn(OpenFromIcon.with(LauncherPrefs(), false)))
    }

    @Test
    fun turnedOffAndOnAgainNothingIsStored() {
        val off = OpenFromIcon.with(LauncherPrefs(), false)

        assertFalse(HomeScreens.decode(off.homeScreens).openFromIcon)
        assertEquals("", OpenFromIcon.with(off, true).homeScreens)
    }

    @Test
    fun theOtherHomeScreenSettingsStayAsTheyWere() {
        val list = LauncherPrefs(homeScreens = HomeScreens(experimental = true, mode = LauncherMode.LIST).encode())
        val off = OpenFromIcon.with(list, false)

        assertEquals(LauncherMode.LIST, HomeScreens.mode(off))
        assertFalse(OpenFromIcon.isOn(HomeScreens.withPreviewsInRow(off, true)))
    }

    @Test
    fun onlyAdaptiveIconHasAnIconToOpenFrom() {
        val applying = LaunchAnimation.entries.filter { OpenFromIcon.applies(LauncherPrefs(launchAnimation = it)) }

        assertEquals(listOf(LaunchAnimation.ADAPTIVE_ICON), applying)
    }
}
