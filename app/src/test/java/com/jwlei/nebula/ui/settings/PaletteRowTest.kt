package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.ColorPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.theme.AccentColor
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.ColorPresets
import com.jwlei.nebula.ui.theme.MaterialSurfaces
import com.jwlei.nebula.ui.theme.PaletteSourceMode
import com.jwlei.nebula.ui.theme.StyleConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Launcher palette is one choice over two stored settings: whether a palette
// colours the surfaces, and which.
class PaletteRowTest {

    private fun pick(prefs: LauncherPrefs, choice: PaletteSourceMode?) =
        LauncherPreferences.applied(prefs, PaletteRow.writes(prefs, choice))

    @Test
    fun whatIsPickedIsWhatShows() {
        PaletteRow.OPTIONS.forEach { assertEquals(it, PaletteRow.current(pick(LauncherPrefs(), it)), "$it") }
    }

    // Default is one look, whichever palette was on before it: none is
    // left under it for themed icons or tinted bars to draw from.
    @Test
    fun nebulasOwnIsTheSameFromAnyPalette() {
        val solid = LauncherPreferences.applied(
            LauncherPrefs(), ColorPresets.writes(LauncherPrefs(), ColorPreset.MATERIAL_SOLID)
        )
        val defaults = PaletteSourceMode.entries.map { pick(pick(solid, it), null) }

        assertFalse(MaterialSurfaces.on(defaults.first()))
        assertEquals(1, defaults.distinct().size)
        assertEquals(LauncherPrefs().colors.paletteSource, defaults.first().colors.paletteSource)
    }

    // An accent left under a palette (the first run's, the phone's) doesn't
    // come back with Default: it is Nebula's, as the Nebula preset gives.
    @Test
    fun defaultGivesNebulasAccentWhateverWasStoredUnderThePalette() {
        val fresh = LauncherPrefs()
        val nebula = LauncherPreferences.applied(fresh, ColorPresets.writes(fresh, ColorPreset.DEFAULT))
        val stored = listOf(
            LauncherPrefs(
                colors = ColorPrefs(accentColor = AccentColor.TEAL, paletteSource = PaletteSourceMode.WALLPAPER)
            ),
            LauncherPrefs(colors = ColorPrefs(accentColor = AccentColor.SYSTEM)),
            LauncherPrefs(
                colors = ColorPrefs(accentColor = AccentColor.CUSTOM, accentCustom = "#AA3300", paletteSeed = "#336699")
            )
        )
        stored.forEach { before ->
            val back = pick(pick(before, PaletteSourceMode.SYSTEM), null)
            assertEquals(nebula.colors.accentColor, back.colors.accentColor, "$before")
            assertEquals(nebula.colors.accentCustom, back.colors.accentCustom, "$before")
            assertEquals(nebula.colors.paletteSeed, back.colors.paletteSeed, "$before")
        }
    }

    // Tapped while it is on already, an option changes nothing: Default took
    // the accent picked under it back to Nebula's.
    @Test
    fun theOptionAlreadyOnChangesNothing() {
        val red = LauncherPrefs(colors = ColorPrefs(accentColor = AccentColor.CUSTOM, accentCustom = "#AA3300"))
        PaletteRow.OPTIONS.forEach { choice ->
            val on = if (choice == null) red else pick(red, choice)
            assertTrue(PaletteRow.picked(on, choice).isEmpty(), "$choice")
        }
        val system = pick(red, PaletteSourceMode.SYSTEM)
        assertFalse(PaletteRow.picked(system, null).isEmpty())
    }

    // Below Android 12 the phone's palette is the wallpaper's by another
    // name: not offered, but for a phone that has it picked already.
    @Test
    fun thePhonesPaletteIsOfferedWhereThereIsOne() {
        val plain = LauncherPrefs()
        val picked = pick(plain, PaletteSourceMode.SYSTEM)

        assertEquals(PaletteRow.OPTIONS, PaletteRow.offered(plain, phoneHasPalette = true))
        assertEquals(
            PaletteRow.OPTIONS - PaletteSourceMode.SYSTEM, PaletteRow.offered(plain, phoneHasPalette = false)
        )
        assertEquals(PaletteRow.OPTIONS, PaletteRow.offered(picked, phoneHasPalette = false))
    }

    @Test
    fun aSetupFromBeforeShowsAsItLooks() {
        val off = LauncherPrefs(colors = ColorPrefs(paletteSource = PaletteSourceMode.WALLPAPER))
        val on = off.withColors { copy(styleConfig = StyleConfig(material = true).encode()) }

        assertEquals(null, PaletteRow.current(off))
        assertEquals(PaletteSourceMode.WALLPAPER, PaletteRow.current(on))
    }
}
