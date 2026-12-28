package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.theme.ContrastRatio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsTabTitlesTest {

    // The longer title has so many letters, each half as wide as it is tall.
    private fun pair(letters: Int, room: Int) =
        TitlePair.of(room, GAP, FULL, LEAST) { size -> (letters * size / 2).toInt() }

    @Test
    fun titlesThatFitAHalfEachStandSideBySide() {
        assertEquals(TitlePair(FULL, sideBySide = true), pair(letters = 8, room = 328))
    }

    @Test
    fun aLongTitleShrinksBothUntilItFitsItsHalf() {
        assertEquals(TitlePair(26f, sideBySide = true), pair(letters = 12, room = 328))
    }

    @Test
    fun titlesTooLongForAHalfStandInTwoLinesAtTheFullSize() {
        assertEquals(TitlePair(FULL, sideBySide = false), pair(letters = 14, room = 328))
    }

    @Test
    fun aTitleTooLongForALineOfItsOwnShrinks() {
        assertEquals(TitlePair(25f, sideBySide = false), pair(letters = 24, room = 300))
        assertEquals(TitlePair(LEAST, sideBySide = false), pair(letters = 40, room = 300))
    }

    // Nebula's light and dark, a pale and a strong page.
    @Test
    fun theOtherTabsTitleIsDimmedAndReads() {
        val looks = listOf(
            0xFF1B1B20 to 0xFFF2F1F6, 0xFFECEEF2 to 0xFF101114, 0xFFFFFFFF to 0xFF000000,
            0xFF201A19 to 0xFFFFDAD4, 0xFFFFFFFF to 0xFF6750A4
        ).map { (ink, page) -> ink.toInt() to page.toInt() }
        for ((ink, page) in looks) {
            val dimmed = ContrastRatio.of(DimTitle.of(ink, page), page)
            assertTrue(dimmed >= ContrastRatio.TEXT_MIN, "reads at $dimmed")
            assertTrue(dimmed <= ContrastRatio.of(ink, page) * 0.6, "dimmed to $dimmed")
        }
    }

    private companion object {
        const val GAP = 8
        const val FULL = 28f
        const val LEAST = 24f
    }
}
