package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.DockPill
import com.jwlei.nebula.ui.theme.AccentColor
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.ColorPresets
import com.jwlei.nebula.ui.theme.ColorReset
import com.jwlei.nebula.ui.theme.PaletteSourceMode
import com.jwlei.nebula.ui.theme.PlainLook
import com.jwlei.nebula.ui.theme.StyleConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: a new install starts on Nebula's own preset as the theme step
// picks it, with the first run's wallpaper colours and Roomy over it.
class FirstRunStartTest {

    private val accents = AccentColor.curated.associateWith { 0xFF2F7DE1.toInt() + it.ordinal }
    private val fresh = LauncherPrefs()
    private val started = LauncherPreferences.applied(
        fresh, OnboardingChoices.start(fresh, null, accents, DeviceProfile.PHONE)
    )
    private val nebula = ColorPresets.onPlain(ColorPreset.DEFAULT)

    @Test
    fun aNewInstallWearsNebulaAsItsPresetGivesIt() {
        val styles = StyleConfig.decode(started.colors.styleConfig)
        assertTrue(PlainLook.isPicked(styles))
        assertEquals(ColorPreset.DEFAULT, ColorPresets.of(started))
        assertEquals(StyleConfig.decode(nebula.colors.styleConfig), styles)
        assertEquals(nebula.drawer.drawerBgOpacity, started.drawer.drawerBgOpacity)
        assertEquals(nebula.dock.dockBgStyle, started.dock.dockBgStyle)
        assertEquals(DockPill.cornerDp(nebula), DockPill.cornerDp(started))
        assertFalse(DrawerExtras.of(started).dock.background)
    }

    // What the colour and density steps show as picked.
    @Test
    fun itsColoursAreTheWallpapersAndItsGridRoomy() {
        assertEquals(PaletteSourceMode.WALLPAPER, started.colors.paletteSource)
        assertEquals(null, OnboardingChoices.colourOf(started, accents))
        assertFalse(SystemColour.isChosen(started, offered = true))
        assertEquals(OnboardingChoices.Density.ROOMY, OnboardingChoices.Density.of(started, DeviceProfile.PHONE))
    }

    // An accent picked by hand in Theme is not the wallpaper's: the colour
    // step marks no tile and names none, rather than Wallpaper.
    @Test
    fun aHandPickedAccentIsNotShownAsTheWallpapers() {
        assertTrue(WallpaperPick.chosen(started, accents))
        val picked = started.withColors { copy(accentColor = AccentColor.CUSTOM, accentCustom = "#00ACC1") }
        assertFalse(WallpaperPick.chosen(picked, accents))
    }

    // Where the phone has an accent of its own (Android 12 on) the start
    // follows it; before that it is the accent closest to the wallpaper.
    @Test
    fun itsAccentFollowsThePhonesWhereThePhoneHasOne() {
        val with = OnboardingChoices.start(fresh, null, accents, DeviceProfile.PHONE, systemAccent = true)
        val without = OnboardingChoices.start(fresh, null, accents, DeviceProfile.PHONE, systemAccent = false)

        assertEquals(AccentColor.SYSTEM, LauncherPreferences.applied(fresh, with).colors.accentColor)
        // The colour step shows Wallpaper as picked: tapped, it changes nothing.
        val begun = LauncherPreferences.applied(fresh, with)
        val tapped = OnboardingChoices.wallpaperWrites(begun, null, accents, systemAccent = true)
        assertEquals(begun, LauncherPreferences.applied(begun, tapped))
        assertEquals(AccentColor.BLUE, LauncherPreferences.applied(fresh, without).colors.accentColor)
        assertEquals(PaletteSourceMode.WALLPAPER, LauncherPreferences.applied(fresh, with).colors.paletteSource)
    }

    @Test
    fun resetAllColorsGoesBackToNebulaAndNotToAPlainInstall() {
        val reset = LauncherPreferences.applied(started, ColorReset.writes(started))
        assertEquals(nebula.colors.styleConfig, reset.colors.styleConfig)
        assertEquals(nebula.drawer.drawerBgOpacity, reset.drawer.drawerBgOpacity)
    }
}
