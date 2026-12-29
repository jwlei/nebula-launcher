package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.onboarding.OnboardingChoices
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.ColorPresets
import com.jwlei.nebula.ui.theme.PlainLook
import com.jwlei.nebula.ui.theme.StyleConfig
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
        assertTrue(PlainLook.isPicked(StyleConfig.decode(fresh.colors.styleConfig)))
        assertEquals(ColorPreset.DEFAULT, ColorPresets.of(fresh))
        assertEquals(OnboardingChoices.Density.ROOMY, OnboardingChoices.Density.of(fresh, profile))
    }

    @Test
    fun theyAreTheFirstRunsStartWithTheDefaultSearchBar() {
        val started = LauncherPreferences.applied(
            LauncherPrefs(), OnboardingChoices.start(LauncherPrefs(), null, emptyMap(), profile)
        )
        assertEquals(started.colors.styleConfig, fresh.colors.styleConfig)
        assertEquals(started.drawer.drawerBgOpacity, fresh.drawer.drawerBgOpacity)
        assertEquals(started.dock.dockBgStyle, fresh.dock.dockBgStyle)
        assertEquals(started.colors.paletteSource, fresh.colors.paletteSource)
        assertEquals(
            DesktopSearchBarConfig.FRESH.placement,
            SearchBarConfig.decode(fresh.search.searchBarConfig).desktop.placement
        )
    }
}
