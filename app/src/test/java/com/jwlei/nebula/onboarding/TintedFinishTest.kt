package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.GlassPrefs
import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.IconPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.theme.ColorSpec
import com.jwlei.nebula.ui.theme.PaletteRole
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.ThemedColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TintedFinishTest {

    @Test
    fun themedColorsAreAndroids() {
        assertEquals(ColorSpec(PaletteRole.PRIMARY, 90), ThemedColors.plate(night = false).spec)
        assertEquals(ColorSpec(PaletteRole.PRIMARY, 30), ThemedColors.glyph(night = false).spec)
        assertEquals(ColorSpec(PaletteRole.SECONDARY, 20), ThemedColors.plate(night = true).spec)
        assertEquals(ColorSpec(PaletteRole.PRIMARY, 80), ThemedColors.glyph(night = true).spec)
    }

    @Test
    fun tintedBarsMatchTheIcons() {
        for (night in listOf(false, true)) {
            val bar = styles(OnboardingChoices.Finish.TINTED, LauncherPrefs(), night).styleFor(SurfaceId.SEARCH_BAR)
            assertEquals(ThemedColors.plate(night).spec, bar.surface)
            assertEquals(ThemedColors.glyph(night).spec, bar.text)
            assertEquals(ThemedColors.glyph(night).spec, bar.accent)
        }
    }

    @Test
    fun anotherFinishTakesOffNewAndOldTintsOnly() {
        val tints = listOf(false, true).map { night ->
            styles(OnboardingChoices.Finish.TINTED, LauncherPrefs(), night).styleFor(SurfaceId.SEARCH_BAR)
        } + listOf(tint(90, 40), tint(20, 80))
        for (style in tints) assertEquals(StyleConfig.EMPTY, afterOriginal(style))

        val own = SurfaceStyle(surface = ColorSpec(fixed = "#FF102030"))
        assertEquals(own, afterOriginal(own).styleFor(SurfaceId.SEARCH_BAR))
    }

    // Over the first run's start (the Nebula preset, whose surfaces have no
    // style of their own) the tint is the bars' own, so it shows.
    @Test
    fun tintedBarsOverTheFirstRunsStartAreTheirOwn() {
        val fresh = LauncherPrefs()
        val started = LauncherPreferences.applied(
            fresh, OnboardingChoices.start(fresh, null, emptyMap(), DeviceProfile.PHONE)
        )
        val tinted = applied(OnboardingChoices.Finish.TINTED, started)
        val styles = StyleConfig.decode(tinted.colors.styleConfig)
        assertTrue(styles.isOwn(SurfaceId.SEARCH_BAR))
        assertEquals(ThemedColors.bar(night = false), styles.effective(SurfaceId.SEARCH_BAR))

        val original = StyleConfig.decode(applied(OnboardingChoices.Finish.ORIGINAL, tinted).colors.styleConfig)
        assertFalse(original.isOwn(SurfaceId.SEARCH_BAR))
        assertEquals(StyleConfig.decode(started.colors.styleConfig), original)
    }

    @Test
    fun glassTurnsTheGlassOnAsItWasSetAndOthersTurnItOff() {
        val set = LauncherPrefs(icons = IconPrefs(iconGlass = IconGlass.OFF, iconGlassFrost = 40))
        val glass = applied(OnboardingChoices.Finish.GLASS, set)
        assertEquals(IconGlass.CLEAR, glass.icons.iconGlass)
        assertEquals(40, glass.icons.iconGlassFrost)
        assertEquals(IconGlass.CLEAR, bars(glass).desktop.glassStored.style)
        assertEquals(IconGlass.CLEAR, bars(glass).drawer.glassStored.style)
        assertEquals(OnboardingChoices.Finish.GLASS, OnboardingChoices.Finish.of(glass))

        val original = applied(OnboardingChoices.Finish.ORIGINAL, glass)
        assertNull(GlassPrefs.icons(original))
        assertNull(bars(original).desktop.pane)
        assertNull(bars(original).drawer.pane)
        assertEquals(40, original.icons.iconGlassFrost)
        assertEquals(OnboardingChoices.Finish.ORIGINAL, OnboardingChoices.Finish.of(original))
    }

    @Test
    fun anOldGlassStyleIsTheGlassFinish() {
        for (style in listOf(IconGlass.FROSTED, IconGlass.CLEAR, IconGlass.SMOKED)) {
            assertEquals(
                OnboardingChoices.Finish.GLASS,
                OnboardingChoices.Finish.of(LauncherPrefs(icons = IconPrefs(iconGlass = style)))
            )
        }
    }

    private fun applied(finish: OnboardingChoices.Finish, prefs: LauncherPrefs): LauncherPrefs =
        LauncherPreferences.applied(prefs, finish.writes(prefs, night = false))

    private fun bars(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.search.searchBarConfig)

    // The tint the Tinted finish gave the bars up to v0.3.0.
    private fun tint(plate: Int, ink: Int): SurfaceStyle {
        val text = ColorSpec(PaletteRole.PRIMARY, ink)
        return SurfaceStyle(surface = ColorSpec(PaletteRole.NEUTRAL, plate), text = text, accent = text)
    }

    private fun afterOriginal(bar: SurfaceStyle): StyleConfig {
        val prefs = LauncherPrefs(
            colors = ColorPrefs(styleConfig = StyleConfig.EMPTY.with(SurfaceId.SEARCH_BAR, bar).encode())
        )
        return styles(OnboardingChoices.Finish.ORIGINAL, prefs, night = false)
    }

    private fun styles(finish: OnboardingChoices.Finish, prefs: LauncherPrefs, night: Boolean): StyleConfig =
        StyleConfig.decode(finish.writes(prefs, night).first { it.spec == Pref.styleConfig }.value as String)
}
