package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsColorsTest {

    // Page color is gone: a colour stored or backed up from it must not leave
    // Settings in a look no row can change.
    @Test
    fun aPageColourFromBeforeReadsAsTheTheme() {
        assertEquals(SettingsColors.THEME, SettingsColors.Names.parse("CUSTOM"))
        assertEquals(SettingsColors.SYSTEM, SettingsColors.Names.parse("SYSTEM"))
    }

    // Default from before Theme came moves to Theme, once: Nebula's own is
    // stored under a name of its own now, which stays.
    @Test
    fun defaultFromBeforeMovesToTheThemeAndNebulasOwnStays() {
        assertEquals(SettingsColors.THEME, SettingsColors.Names.parse("DEFAULT"))
        assertEquals(SettingsColors.NEBULA, SettingsColors.Names.parse(SettingsColors.NEBULA.name))
        assertEquals(SettingsColors.BLACK, SettingsColors.Names.parse(SettingsColors.BLACK.name))
    }

    // A fresh install's is the row's Default, Nebula's own colours, so
    // Settings and the pickers don't turn the wallpaper's colour.
    @Test
    fun aFreshInstallHasNebulasOwn() {
        assertEquals(SettingsColors.NEBULA, LauncherPrefs().colors.settingsColors)
    }

    // A see-through window is made solid; a dark one keeps its colour as the
    // page and lifts its cards, its text the window's.
    @Test
    fun aDarkWindowBecomesASolidPageWithLiftedCards() {
        val scheme = SettingsColors.fromWindow(0x80202040.toInt(), text = 0xCCFFFFFF.toInt(), textPicked = false)

        assertEquals(0xFF202040.toInt(), scheme.page)
        assertEquals(0xFFFFFFFF.toInt(), scheme.ink)
        assertTrue(Contrast.tone(scheme.card) > Contrast.tone(scheme.page))
        assertTrue(Contrast.tone(scheme.inkSecondary) < Contrast.tone(scheme.ink))
    }

    // A white window would give white cards on a white page: the page steps
    // toward the text so the cards still show.
    @Test
    fun aWhiteWindowsCardsStandOutFromItsPage() {
        val scheme = SettingsColors.fromWindow(window = -1, text = Styles.DARK_TEXT, textPicked = false)

        assertEquals(-1, scheme.card)
        assertTrue(Contrast.tone(scheme.page) < Contrast.tone(scheme.card))
    }

    // Under half its opacity a window keeps the theme's text, which its
    // colour made solid may be no ground for.
    @Test
    fun aFaintWindowsTextReadsOnItsColourMadeSolid() {
        val pale = 0x4DF2E9D8
        val dark = 0x4D1C1D22

        assertEquals(Styles.DARK_TEXT, SettingsColors.fromWindow(pale, text = -1, textPicked = false).ink)
        assertEquals(-1, SettingsColors.fromWindow(dark, text = Styles.DARK_TEXT, textPicked = false).ink)
        // One that reads there already stays, whatever its shade.
        val gray = 0xFF404040.toInt()
        assertEquals(gray, SettingsColors.fromWindow(pale, text = gray, textPicked = false).ink)
    }

    @Test
    fun aPickedTextColorIsNeverChanged() {
        assertEquals(-1, SettingsColors.fromWindow(0x4DF2E9D8, text = -1, textPicked = true).ink)
        assertEquals(
            Styles.DARK_TEXT,
            SettingsColors.fromWindow(0x4D1C1D22, text = Styles.DARK_TEXT, textPicked = true).ink
        )
    }

    // Each preset's windows and menus, in the theme's colours where it sets
    // none. Material's take the palette's tones instead (themed).
    @Test
    fun everyPresetKeepsItsWindowsText() {
        for (preset in ColorPreset.entries) {
            val config = StyleConfig.decode(ColorPresets.onPlain(preset).colors.styleConfig)
            if (config.material) continue
            for (night in listOf(true, false)) {
                val style = MaterialOverrides.worn(config, SurfaceId.POPUP).inMode(night)
                val surface = argb(style.surface) ?: if (night) 0xFF1C1D22.toInt() else -1
                val text = argb(style.text) ?: if (night) -1 else Styles.DARK_TEXT
                val scheme = SettingsColors.fromWindow(surface, text, textPicked = !style.text.isDefault)
                assertEquals(text, scheme.ink, "$preset, night $night")
            }
        }
    }

    private fun argb(spec: ColorSpec): Int? = spec.fixed?.let { (0xFF shl 24) or it.removePrefix("#").toInt(16) }

    @Test
    fun blackKeepsNebulasTextOnABlackPage() {
        val own = SettingsColors.Scheme(page = 1, card = 2, ink = 3, inkSecondary = 4, divider = 5)
        val black = SettingsColors.onBlack(own)

        assertEquals(0xFF000000.toInt(), black.page)
        assertEquals(own.ink, black.ink)
        assertEquals(own.inkSecondary, black.inkSecondary)
    }
}
