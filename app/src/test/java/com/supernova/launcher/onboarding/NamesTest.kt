package com.supernova.launcher.onboarding

import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LabelFont
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The names step reads the lettering back from the settings, Quick start
// included, where the user may have a font of their own.
class NamesTest {

    @Test
    fun theUsersOwnFontIsNoTileAndDoesNotFail() {
        val prefs = LauncherPrefs(labelFont = LabelFont.OWN)
        assertNull(OnboardingChoices.Names.of(prefs))
        assertNull(OnboardingChoices.Look.of(prefs, DeviceProfile.PHONE))
    }

    @Test
    fun eachTilesLetteringReadsBackAsThatTile() {
        for (names in OnboardingChoices.Names.entries) {
            val prefs = LauncherPrefs(
                showLabels = names.font != null,
                labelFont = names.font ?: LabelFont.DEFAULT
            )
            assertEquals(names, OnboardingChoices.Names.of(prefs))
        }
    }
}
