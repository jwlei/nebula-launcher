package com.supernova.launcher.onboarding

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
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

    // Quick start again, over a dock of five: the fifth went at a tap on Roomy.
    @Test
    fun aSecondRunsDensityHidesNoIconOfTheDock() {
        val model = LauncherModel(
            items = List(5) {
                LauncherItem(id = "$it", itemType = ItemType.APP, container = ContainerType.DOCK, rank = it)
            }
        )
        val roomy = OnboardingChoices.Density.ROOMY.writes(DeviceProfile.PHONE)
        val prefs = LauncherPrefs(dockCount = 5, dockPages = 1)
        val after = LauncherPreferences.applied(prefs, OnboardingChoices.keepingDock(roomy, model, prefs))

        assertEquals(5, after.dockCount)
        assertEquals(LauncherPreferences.applied(prefs, roomy), after.copy(dockCount = 4))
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
