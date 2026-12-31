package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import com.jwlei.nebula.ui.settings.OverrideStart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// Default is the preset's look, or Nebula's own with none set.
class ThemeDefaultsTest {

    private val red = SurfaceStyle(surface = ColorSpec(fixed = "#FF800000"), alpha = 0.1f, borderWidth = 3)
    private val themed = SurfaceGroup.entries.flatMap { it.surfaces }

    private fun wearing(preset: ColorPreset) =
        LauncherPreferences.applied(LauncherPrefs(), ColorPresets.writes(LauncherPrefs(), preset))

    private fun LauncherPrefs.styles() = StyleConfig.decode(colors.styleConfig)

    // The surface overridden: its own style, opacity, border and blur.
    private fun LauncherPrefs.overridden(id: SurfaceId): LauncherPrefs {
        val config = MaterialOverrides.withEdited(styles().withOwn(id, true), id, red)
        return BackdropStrength.with(withColors { copy(styleConfig = config.encode()) }, id, 300)
    }

    @Test
    fun itIsThePresetsWhateverTheSurfaceWasGiven() {
        for (preset in ColorPreset.entries) for (id in themed) {
            val worn = wearing(preset)
            val changed = worn.overridden(id)
            val expected = MaterialOverrides.worn(worn.styles(), id)
            assertEquals(expected, ThemeDefaults.style(changed.styles(), id), "$preset $id")
            assertEquals(BackdropStrength.of(worn, id), ThemeDefaults.blur(changed.styles(), id), "$preset $id")
        }
    }

    // Changed on the Theme page, it is still the preset to go back to.
    @Test
    fun aChangedPresetIsStillTheDefault() {
        val blue = SurfaceStyle(surface = ColorSpec(fixed = "#FF0000FF"), alpha = 0.6f, blur = 40)
        val worn = wearing(ColorPreset.BLACK_GRAPHITE).styles()
        val config = SurfaceGroup.entries.fold(worn) { styles, group -> styles.withGeneral(group, blue) }
        val changed = LauncherPrefs(
            colors = ColorPrefs(styleConfig = config.encode())
        ).overridden(SurfaceId.DOCK).styles()

        assertEquals(worn.effective(SurfaceId.DOCK).surface, ThemeDefaults.style(changed, SurfaceId.DOCK).surface)
        val bars = ThemeDefaults.general(changed, SurfaceGroup.BARS)
        assertEquals(worn.generalFor(SurfaceGroup.BARS).surface, bars.surface)
        assertEquals(0, ThemeDefaults.blur(changed, SurfaceId.DOCK))
    }

    @Test
    fun withNoPresetItIsNebulasOwn() {
        val blue = SurfaceStyle(surface = ColorSpec(fixed = "#FF0000FF"), alpha = 0.6f, blur = 40)
        val config = StyleConfig.EMPTY.withGeneral(SurfaceGroup.PANELS, blue).withOwn(SurfaceId.DOCK, true)

        assertEquals(SurfaceStyle(), ThemeDefaults.style(config, SurfaceId.DOCK))
        assertEquals(SurfaceStyle(), ThemeDefaults.general(config, SurfaceGroup.PANELS))
        assertEquals(LauncherPrefs().dock.dockBgBlur, ThemeDefaults.blur(config, SurfaceId.DOCK))
    }

    // One picked before its name was kept is told by its styles.
    @Test
    fun aPresetFromBeforeIsStillKnown() {
        for (preset in ColorPreset.entries - ColorPreset.DEFAULT) {
            val worn = wearing(preset)
            val old = worn.styles().copy(preset = null)
            assertEquals(preset, ActingPreset.of(old.withOwn(SurfaceId.DOCK, true)))
            assertEquals(preset, ColorPresets.of(old))
            assertTrue(ColorPresets.isUntouched(worn.withColors { copy(styleConfig = old.encode()) }))
        }
    }

    @Test
    fun anAccentPickedOverAPresetIsNotUndone() {
        val recolored = ColorPresets.recolored(wearing(ColorPreset.CLEAR_GLASS).styles())
        val drawer = ThemeDefaults.style(recolored.with(SurfaceId.DRAWER, red), SurfaceId.DRAWER)

        assertEquals(recolored.styleFor(SurfaceId.DRAWER), drawer)
        assertTrue(drawer.accent.isDefault)
    }

    @Test
    fun theHomeScreenHasNoTintOrBlur() {
        val soft = wearing(ColorPreset.SOFT_BLUR).overridden(SurfaceId.HOME).styles()
        assertEquals(0, ThemeDefaults.blur(soft, SurfaceId.HOME))
        assertEquals(SurfaceStyle(), ThemeDefaults.style(soft, SurfaceId.HOME))
        assertEquals(0, ThemeDefaults.blur(StyleConfig.EMPTY, SurfaceId.HOME))
    }

    // A reset of the drawer's page leaves it as solid as its preset has it.
    @Test
    fun aPresetsOwnDrawerStaysItsOwn() {
        val glass = wearing(ColorPreset.CLEAR_GLASS).styles()
        assertTrue(ThemeDefaults.isOwn(glass.withOwn(SurfaceId.DRAWER, false), SurfaceId.DRAWER))
        assertFalse(ThemeDefaults.isOwn(glass.withOwn(SurfaceId.DOCK, true), SurfaceId.DOCK))
    }

    @Test
    fun overridingTheThemeStartsFromWhatIsDrawn() {
        for (preset in ColorPreset.entries) for (id in themed) {
            val worn = wearing(preset)
            val on = LauncherPreferences.applied(worn, OverrideStart.surface(worn, id).writes)
            assertEquals(worn.styles().effective(id).copy(blur = null), on.styles().effective(id).copy(blur = null))
            assertEquals(BackdropStrength.of(worn, id), BackdropStrength.of(on, id), "$preset $id")
        }
    }

    @Test
    fun aRowsDefaultReadsTheThemesBorder() {
        val worn = wearing(ColorPreset.CLEAR_GLASS)
        val target = ThemeDefaults.onto(worn.overridden(SurfaceId.DOCK), LauncherPrefs())
        val border = assertNotNull(worn.styles().effective(SurfaceId.DOCK).borderWidth)
        assertEquals(border, target.styles().effective(SurfaceId.DOCK).borderWidth)
    }
}
