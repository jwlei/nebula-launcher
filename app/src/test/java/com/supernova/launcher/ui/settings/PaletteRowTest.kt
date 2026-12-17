package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.ui.theme.StyleConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// Color palette is one choice over two stored settings: whether a palette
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
        assertEquals(LauncherPrefs().paletteSource, defaults.first().paletteSource)
    }

    @Test
    fun aSetupFromBeforeShowsAsItLooks() {
        val off = LauncherPrefs(paletteSource = PaletteSourceMode.WALLPAPER)
        val on = off.copy(styleConfig = StyleConfig(material = true).encode())

        assertEquals(null, PaletteRow.current(off))
        assertEquals(PaletteSourceMode.WALLPAPER, PaletteRow.current(on))
    }
}
