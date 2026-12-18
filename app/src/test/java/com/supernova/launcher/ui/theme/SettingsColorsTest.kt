package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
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
        assertEquals(SettingsColors.NEBULA, LauncherPrefs().settingsColors)
    }

    // A see-through window is made solid; a dark one keeps its colour as the
    // page and lifts its cards, its text the window's.
    @Test
    fun aDarkWindowBecomesASolidPageWithLiftedCards() {
        val scheme = SettingsColors.fromWindow(window = 0x80202040.toInt(), text = 0xCCFFFFFF.toInt())

        assertEquals(0xFF202040.toInt(), scheme.page)
        assertEquals(0xFFFFFFFF.toInt(), scheme.ink)
        assertTrue(Contrast.tone(scheme.card) > Contrast.tone(scheme.page))
        assertTrue(Contrast.tone(scheme.inkSecondary) < Contrast.tone(scheme.ink))
    }

    // A white window would give white cards on a white page: the page steps
    // toward the text so the cards still show.
    @Test
    fun aWhiteWindowsCardsStandOutFromItsPage() {
        val scheme = SettingsColors.fromWindow(window = -1, text = 0xFF11161D.toInt())

        assertEquals(-1, scheme.card)
        assertTrue(Contrast.tone(scheme.page) < Contrast.tone(scheme.card))
    }

    @Test
    fun blackKeepsNebulasTextOnABlackPage() {
        val own = SettingsColors.Scheme(page = 1, card = 2, ink = 3, inkSecondary = 4, divider = 5)
        val black = SettingsColors.onBlack(own)

        assertEquals(0xFF000000.toInt(), black.page)
        assertEquals(own.ink, black.ink)
        assertEquals(own.inkSecondary, black.inkSecondary)
    }
}
