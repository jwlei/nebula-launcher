package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula (#38): when a title's lines send its value under it (TitleValueRow).
class WordBreaksTest {

    // Each line ends where the text has a bar.
    private fun breaks(lines: String): Boolean {
        val parts = lines.split("|")
        val ends = parts.indices.map { index -> parts.take(index + 1).sumOf { it.length } }
        return WordBreaks.any(parts.joinToString(""), ends)
    }

    @Test
    fun `a title on one line breaks nothing`() = assertFalse(breaks("Motyw"))

    @Test
    fun `lines may end between words`() {
        assertFalse(breaks("Paleta |launchera"))
        assertFalse(breaks("Lichte/|donkere |modus"))
        assertFalse(breaks("Icon-|Form"))
    }

    @Test
    fun `a line that ends inside a word breaks it`() {
        assertTrue(breaks("Moty|w"))
        assertTrue(breaks("Couleur |d’ac|centuation"))
        assertTrue(breaks("Акцен|тный |цвет"))
    }

    // It writes no spaces, so where one word ends isn't told.
    @Test
    fun `any line of Japanese that ends at a letter counts`() {
        assertTrue(breaks("ランチャーのパ|レット"))
        assertFalse(breaks("グリッド、|壁紙"))
    }
}
