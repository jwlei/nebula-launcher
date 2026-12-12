package com.supernova.launcher.onboarding

import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

class DensityTest {

    @Test
    fun theDrawerHasAsManyColumnsAsTheGridAndTheDockNoMoreThanTheScreensOwn() {
        for (profile in listOf(DeviceProfile.PHONE, DeviceProfile.MEDIUM, DeviceProfile.EXPANDED)) {
            for (density in OnboardingChoices.Density.entries) {
                val prefs = LauncherPreferences.applied(LauncherPrefs(), density.writes(profile))
                assertEquals(minOf(prefs.gridCols, profile.dockCount), prefs.dockCount, "$density on $profile")
                assertEquals(prefs.gridCols, prefs.drawerColumns, "$density on $profile")
                assertEquals(density, OnboardingChoices.Density.of(prefs, profile))
            }
        }
    }

    @Test
    fun roomyOnAPhoneIsFourByFiveAtOneHundredTwentyFivePercent() {
        val writes = OnboardingChoices.Density.ROOMY.writes(DeviceProfile.PHONE)
        val prefs = LauncherPreferences.applied(LauncherPrefs(), writes)
        assertEquals(4, prefs.gridCols)
        assertEquals(5, prefs.gridRows)
        assertEquals(4, prefs.dockCount)
        assertEquals(4, prefs.drawerColumns)
        assertEquals(1.25f, prefs.iconScale, 0.001f)
        assertEquals(1.25f, prefs.dockIconScale, 0.001f)
    }

    @Test
    fun anIconKeepsTheShareOfItsCellAsColumnsAreAdded() {
        for (profile in listOf(DeviceProfile.PHONE, DeviceProfile.MEDIUM, DeviceProfile.EXPANDED)) {
            val shares = OnboardingChoices.Density.entries.map {
                val prefs = LauncherPreferences.applied(LauncherPrefs(), it.writes(profile))
                prefs.iconScale * prefs.gridCols
            }
            shares.forEach { assertEquals(shares.first(), it, 0.001f, "on $profile") }
        }
    }

    @Test
    fun packedOnAPhoneIsSixColumnsAtFiveSixthsOfRoomysSize() {
        val packed = OnboardingChoices.Density.PACKED.writes(DeviceProfile.PHONE)
        val prefs = LauncherPreferences.applied(LauncherPrefs(), packed)
        assertEquals(6, prefs.gridCols)
        assertEquals(5, prefs.dockCount)
        assertEquals(1.25f * 4 / 6, prefs.iconScale, 0.001f)
    }
}
