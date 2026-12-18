package com.supernova.launcher.ui.theme

import com.supernova.launcher.R
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsInkTest {

    private val darkInk = 0xFF1B1B20.toInt()
    private val greyInk = 0xFF5E5E66.toInt()
    private val lightInk = 0xFFECEEF2.toInt()
    private val pickedText = 0xFFFFD54F.toInt()

    @Test
    fun theLightThemesDarkTextTakesTheInkTheDarkPageWanted() {
        val swaps = SettingsInk.swapsFor(listOf(darkInk to lightInk, greyInk to 0xFFB0B0B8.toInt()))
        assertEquals(mapOf(darkInk to lightInk, greyInk to 0xFFB0B0B8.toInt()), swaps)
    }

    @Test
    fun theFirstColourWantedForABaseColourWins() {
        // settingsText (a picked Text colour) before settingsInk, both the
        // same base colour.
        val swaps = SettingsInk.swapsFor(listOf(darkInk to pickedText, darkInk to lightInk))
        assertEquals(mapOf(darkInk to pickedText), swaps)
    }

    private val black = 0xFF000000.toInt()
    private val themeText = 0xFF11161D.toInt()

    // Each resource's base colour in the light theme.
    private fun base(res: Int): Int = when (res) {
        R.color.textSecondary, R.color.settingsTextSecondary -> greyInk
        else -> darkInk
    }

    @Test
    fun aSheetWhoseThemeTextReadsOnItsPageKeepsIt() {
        val swaps = SettingsInk.sheetSwaps(0xFFF4F4F6.toInt(), themeText, darkInk, greyInk, ::base)
        assertTrue(swaps.isEmpty())
    }

    @Test
    fun aBlackSheetInLightModeTakesTheLightInk() {
        val swaps = SettingsInk.sheetSwaps(black, themeText, lightInk, 0xFFB0B0B8.toInt(), ::base)
        assertEquals(lightInk, swaps[themeText])
        assertEquals(lightInk, swaps[darkInk])
        assertEquals(0xFFB0B0B8.toInt(), swaps[greyInk])
    }

    @Test
    fun anInkThatDoesNotReadOnTheSheetEitherGivesWayToWhite() {
        val swaps = SettingsInk.sheetSwaps(black, themeText, darkInk, greyInk, ::base)
        assertEquals(0xFFFFFFFF.toInt(), swaps[themeText])
    }

    @Test
    fun aListShowingItsBaseColourDisabledShowsTheSwappedOne() {
        assertEquals(lightInk, SettingsInk.disabledAs(darkInk, darkInk, lightInk))
    }

    @Test
    fun aListDimmingItsBaseColourDisabledDimsTheSwappedOneAsMuch() {
        val dimmedDark = 0x611B1B20
        assertEquals(0x61ECEEF2, SettingsInk.disabledAs(darkInk, dimmedDark, lightInk))
    }

    @Test
    fun aListsOwnDisabledColourStays() {
        val grey = 0xFF9E9E9E.toInt()
        assertEquals(grey, SettingsInk.disabledAs(darkInk, grey, lightInk))
    }

    @Test
    fun aColourThatStaysTheSameIsNoSwapEvenWhenALaterOneWouldChangeIt() {
        val swaps = SettingsInk.swapsFor(listOf(darkInk to darkInk, darkInk to lightInk, greyInk to null))
        assertTrue(swaps.isEmpty())
    }
}
