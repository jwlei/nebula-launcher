package com.jwlei.nebula.ui

import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.ScreenPrefs
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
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
        assertTrue(OpenFromIcon.isOn(LauncherPrefs(home = HomePrefs(homeScreens = """{"mode":"LIST"}"""))))
        assertFalse(OpenFromIcon.isOn(OpenFromIcon.with(LauncherPrefs(), false)))
    }

    @Test
    fun turnedOffAndOnAgainNothingIsStored() {
        val off = OpenFromIcon.with(LauncherPrefs(), false)

        assertFalse(HomeScreens.decode(off.home.homeScreens).openFromIcon)
        assertEquals("", OpenFromIcon.with(off, true).home.homeScreens)
    }

    @Test
    fun theOtherHomeScreenSettingsStayAsTheyWere() {
        val list = LauncherPrefs(
            home = HomePrefs(homeScreens = HomeScreens(experimental = true, mode = LauncherMode.LIST).encode())
        )
        val off = OpenFromIcon.with(list, false)

        assertEquals(LauncherMode.LIST, HomeScreens.mode(off))
        assertFalse(OpenFromIcon.isOn(HomeScreens.withPreviewsInRow(off, true)))
    }

    @Test
    fun onlyAdaptiveIconHasAnIconToOpenFrom() {
        val applying = LaunchAnimation.entries.filter {
            OpenFromIcon.applies(LauncherPrefs(screen = ScreenPrefs(launchAnimation = it)))
        }

        assertEquals(listOf(LaunchAnimation.ADAPTIVE_ICON), applying)
    }
}
