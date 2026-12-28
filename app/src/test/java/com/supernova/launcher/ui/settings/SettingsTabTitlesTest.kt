package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.theme.ContrastRatio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsTabTitlesTest {

    // Titles of so many letters, each half as wide as the text is tall.
    private fun pair(first: Int, second: Int, room: Int) =
        TitlePair.of(room, GAP, FULL, LEAST) { size -> listOf(first, second).map { (it * size / 2).toInt() } }

    @Test
    fun theSecondStandsAGapAfterTheFirst() {
        assertEquals(TitlePair(FULL, 8 * 16 + GAP), pair(first = 8, second = 5, room = 328))
    }

    @Test
    fun aLongPairShrinksUntilItFitsOneLine() {
        val (size, second) = pair(first = 13, second = 8, room = 300)
        assertEquals(27f, size)
        assertEquals((13 * 27f / 2).toInt() + GAP, second)
    }

    @Test
    fun aPairTooLongForOneLineStandsInTwoAtTheFullSize() {
        assertEquals(TitlePair(FULL, null), pair(first = 18, second = 12, room = 300))
    }

    @Test
    fun aTitleTooLongForALineOfItsOwnShrinks() {
        assertEquals(TitlePair(30f, null), pair(first = 20, second = 12, room = 300))
        assertEquals(TitlePair(LEAST, null), pair(first = 40, second = 12, room = 300))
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
        const val GAP = 16
        const val FULL = 32f
        const val LEAST = 24f
    }
}
