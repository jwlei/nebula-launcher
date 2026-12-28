package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The names under the pictures of a folder icon's arrangements, three tiles
// across, where a letter is half as wide as the text is high.
class TileNameTextTest {

    private fun words(name: String) = TileNameText.unbroken(name).split(' ')

    private fun fitted(name: String, size: Float, room: Int = 98) =
        TileNameText.fitted(size, room, words(name)) { word, at -> word.length * at / 2 }

    @Test
    fun aGridsNumbersStayOnOneLine() {
        val grid = listOf("Auto", "grid", "(2\u00A0×\u00A02", "or", "3\u00A0×\u00A03)")
        assertEquals(grid, words("Auto grid (2 × 2 or 3 × 3)"))
        assertEquals("Halo", TileNameText.unbroken("Halo"))
    }

    @Test
    fun aNameOfTwoLinesKeepsItsSize() {
        for (name in listOf("Halo", "First large, two below", "First with a badge")) {
            assertEquals(13f, fitted(name, 13f), name)
        }
    }

    // Three lines at the usual size, and a word wider than its tile.
    @Test
    fun aLongerOneIsDrawnSmaller() {
        val long = fitted("Automatisk rutenett (2 × 2 eller 3 × 3)", 13f)
        assertTrue(long in 9f..12f, "$long")
        val word = fitted("Zufallsanordnung", 15f)
        assertTrue(word * 16 / 2 <= 98, "$word")
        // Never under half, though it is cut then.
        assertEquals(6.5f, fitted("a name of very many words ".repeat(5).trim(), 13f), 0.7f)
    }
}
