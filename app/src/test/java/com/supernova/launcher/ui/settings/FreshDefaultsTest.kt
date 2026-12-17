package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.onboarding.OnboardingChoices
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PlainLook
import com.supernova.launcher.ui.theme.StyleConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Nebula: "default" in Settings, and Reset to default, are what a new
// install starts with: the first run's start, the Nebula preset and Roomy.
class FreshDefaultsTest {

    private val profile = DeviceProfile.PHONE
    private val fresh = RowReset.fresh(profile)

    @Test
    fun theDefaultsWearNebulaOnRoomy() {
        assertTrue(PlainLook.isPicked(StyleConfig.decode(fresh.styleConfig)))
        assertEquals(ColorPreset.DEFAULT, ColorPresets.of(fresh))
        assertEquals(OnboardingChoices.Density.ROOMY, OnboardingChoices.Density.of(fresh, profile))
    }

    @Test
    fun theyAreTheFirstRunsStartWithTheDefaultSearchBar() {
        val started = LauncherPreferences.applied(
            LauncherPrefs(), OnboardingChoices.start(LauncherPrefs(), null, emptyMap(), profile)
        )
        assertEquals(started.styleConfig, fresh.styleConfig)
        assertEquals(started.drawerBgOpacity, fresh.drawerBgOpacity)
        assertEquals(started.dockBgStyle, fresh.dockBgStyle)
        assertEquals(started.paletteSource, fresh.paletteSource)
        assertEquals(
            DesktopSearchBarConfig.FRESH.placement,
            SearchBarConfig.decode(fresh.searchBarConfig).desktop.placement
        )
    }
}
