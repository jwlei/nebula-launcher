package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import kotlin.test.Test
import kotlin.test.assertEquals

class DensityTest {

    @Test
    fun theDrawerHasAsManyColumnsAsTheGridAndTheDockNoMoreThanTheScreensOwn() {
        for (profile in listOf(DeviceProfile.PHONE, DeviceProfile.MEDIUM, DeviceProfile.EXPANDED)) {
            for (density in OnboardingChoices.Density.entries) {
                val prefs = LauncherPreferences.applied(LauncherPrefs(), density.writes(profile))
                assertEquals(
                    minOf(prefs.home.gridCols, profile.dockCount), prefs.dock.dockCount, "$density on $profile"
                )
                assertEquals(prefs.home.gridCols, prefs.drawer.drawerColumns, "$density on $profile")
                assertEquals(density, OnboardingChoices.Density.of(prefs, profile))
            }
        }
    }

    @Test
    fun roomyOnAPhoneIsFourByFiveAtOneHundredTwentyFivePercent() {
        val writes = OnboardingChoices.Density.ROOMY.writes(DeviceProfile.PHONE)
        val prefs = LauncherPreferences.applied(LauncherPrefs(), writes)
        assertEquals(4, prefs.home.gridCols)
        assertEquals(5, prefs.home.gridRows)
        assertEquals(4, prefs.dock.dockCount)
        assertEquals(4, prefs.drawer.drawerColumns)
        assertEquals(1.25f, prefs.icons.iconScale, 0.001f)
        assertEquals(1.25f, prefs.dock.dockIconScale, 0.001f)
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
        val prefs = LauncherPrefs(dock = DockPrefs(dockCount = 5, dockPages = 1))
        val after = LauncherPreferences.applied(prefs, OnboardingChoices.keepingDock(roomy, model, prefs))

        assertEquals(5, after.dock.dockCount)
        assertEquals(LauncherPreferences.applied(prefs, roomy), after.withDock { copy(dockCount = 4) })
    }

    @Test
    fun anIconKeepsTheShareOfItsCellAsColumnsAreAdded() {
        for (profile in listOf(DeviceProfile.PHONE, DeviceProfile.MEDIUM, DeviceProfile.EXPANDED)) {
            val shares = OnboardingChoices.Density.entries.map {
                val prefs = LauncherPreferences.applied(LauncherPrefs(), it.writes(profile))
                prefs.icons.iconScale * prefs.home.gridCols
            }
            shares.forEach { assertEquals(shares.first(), it, 0.001f, "on $profile") }
        }
    }

    @Test
    fun packedOnAPhoneIsSixColumnsAtFiveSixthsOfRoomysSize() {
        val packed = OnboardingChoices.Density.PACKED.writes(DeviceProfile.PHONE)
        val prefs = LauncherPreferences.applied(LauncherPrefs(), packed)
        assertEquals(6, prefs.home.gridCols)
        assertEquals(5, prefs.dock.dockCount)
        assertEquals(1.25f * 4 / 6, prefs.icons.iconScale, 0.001f)
    }
}
