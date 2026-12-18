package com.supernova.launcher.onboarding

import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DockPill
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.ColorReset
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.ui.theme.PlainLook
import com.supernova.launcher.ui.theme.StyleConfig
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
        val styles = StyleConfig.decode(started.styleConfig)
        assertTrue(PlainLook.isPicked(styles))
        assertEquals(ColorPreset.DEFAULT, ColorPresets.of(started))
        assertEquals(StyleConfig.decode(nebula.styleConfig), styles)
        assertEquals(nebula.drawerBgOpacity, started.drawerBgOpacity)
        assertEquals(nebula.dockBgStyle, started.dockBgStyle)
        assertEquals(DockPill.cornerDp(nebula), DockPill.cornerDp(started))
        assertFalse(DrawerExtras.of(started).dock.background)
    }

    // What the colour and density steps show as picked.
    @Test
    fun itsColoursAreTheWallpapersAndItsGridRoomy() {
        assertEquals(PaletteSourceMode.WALLPAPER, started.paletteSource)
        assertEquals(null, OnboardingChoices.colourOf(started, accents))
        assertFalse(SystemColour.isChosen(started, offered = true))
        assertEquals(OnboardingChoices.Density.ROOMY, OnboardingChoices.Density.of(started, DeviceProfile.PHONE))
    }

    // An accent picked by hand in Theme is not the wallpaper's: the colour
    // step marks no tile and names none, rather than Wallpaper.
    @Test
    fun aHandPickedAccentIsNotShownAsTheWallpapers() {
        assertTrue(WallpaperPick.chosen(started, accents))
        val picked = started.copy(accentColor = AccentColor.CUSTOM, accentCustom = "#00ACC1")
        assertFalse(WallpaperPick.chosen(picked, accents))
    }

    // Where the phone has an accent of its own (Android 12 on) the start
    // follows it; before that it is the accent closest to the wallpaper.
    @Test
    fun itsAccentFollowsThePhonesWhereThePhoneHasOne() {
        val with = OnboardingChoices.start(fresh, null, accents, DeviceProfile.PHONE, systemAccent = true)
        val without = OnboardingChoices.start(fresh, null, accents, DeviceProfile.PHONE, systemAccent = false)

        assertEquals(AccentColor.SYSTEM, LauncherPreferences.applied(fresh, with).accentColor)
        // The colour step shows Wallpaper as picked: tapped, it changes nothing.
        val begun = LauncherPreferences.applied(fresh, with)
        val tapped = OnboardingChoices.wallpaperWrites(begun, null, accents, systemAccent = true)
        assertEquals(begun, LauncherPreferences.applied(begun, tapped))
        assertEquals(AccentColor.BLUE, LauncherPreferences.applied(fresh, without).accentColor)
        assertEquals(PaletteSourceMode.WALLPAPER, LauncherPreferences.applied(fresh, with).paletteSource)
    }

    @Test
    fun resetAllColorsGoesBackToNebulaAndNotToAPlainInstall() {
        val reset = LauncherPreferences.applied(started, ColorReset.writes(started))
        assertEquals(nebula.styleConfig, reset.styleConfig)
        assertEquals(nebula.drawerBgOpacity, reset.drawerBgOpacity)
    }
}
