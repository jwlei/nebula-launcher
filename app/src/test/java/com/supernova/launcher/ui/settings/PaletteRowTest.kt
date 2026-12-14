package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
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

    @Test
    fun nebulasOwnKeepsTheStoredPaletteForThemedIcons() {
        val own = pick(pick(LauncherPrefs(), PaletteSourceMode.CUSTOM), null)

        assertFalse(MaterialSurfaces.on(own))
        assertEquals(PaletteSourceMode.CUSTOM, own.paletteSource)
    }

    @Test
    fun aSetupFromBeforeShowsAsItLooks() {
        val off = LauncherPrefs(paletteSource = PaletteSourceMode.WALLPAPER)
        val on = off.copy(styleConfig = StyleConfig(material = true).encode())

        assertEquals(null, PaletteRow.current(off))
        assertEquals(PaletteSourceMode.WALLPAPER, PaletteRow.current(on))
    }
}
