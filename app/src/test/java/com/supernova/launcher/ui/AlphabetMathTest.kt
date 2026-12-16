package com.supernova.launcher.ui

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlphabetMathTest {

    private val alphabet = listOf("A", "B", "C", "D")

    @Test
    fun `only letters with apps show, numbers first, then the alphabet, then other scripts`() {
        assertEquals(listOf("#", "B", "Ж"), AlphabetMath.letters(alphabet, listOf("#", "B", "Ж")))
    }

    @Test
    fun `a list sorted Z to A turns the column upside down`() {
        assertEquals(listOf("D", "B", "A"), AlphabetMath.letters(alphabet, listOf("D", "B", "A")))
    }

    @Test
    fun `a letter with no apps takes the list to the next letter that has some`() {
        val letters = listOf("#", "A", "B", "C", "D")
        // Sections: A is 0, C is 1. # and A go to A; B and C to C; D, past
        // the last, back to C.
        assertArrayEquals(intArrayOf(0, 0, 1, 1, 1), AlphabetMath.targets(letters, listOf("A", "C")))
        assertArrayEquals(intArrayOf(-1, -1), AlphabetMath.targets(listOf("#", "A"), emptyList()))
    }

    @Test
    fun `the finger's place is counted in letters and kept on the column`() {
        assertEquals(2.5f, AlphabetMath.position(25f, 0f, 50f, 5), 0.001f)
        assertEquals(0f, AlphabetMath.position(-10f, 0f, 50f, 5), 0.001f)
        assertTrue(AlphabetMath.position(80f, 0f, 50f, 5) < 5f)
    }

    @Test
    fun `the column is a share of the screen, centred, and never past the track`() {
        // 60% of a 1000 screen on a 100..900 track: 600 high, centred.
        assertArrayEquals(floatArrayOf(200f, 800f), AlphabetMath.column(100f, 900f, 1000f, 0.6f), 0.001f)
        // Taller than the track: the track.
        assertArrayEquals(floatArrayOf(100f, 900f), AlphabetMath.column(100f, 900f, 1000f, 1f), 0.001f)
    }

    @Test
    fun `the wave is highest under the finger and gone a few letters away`() {
        assertEquals(1f, AlphabetMath.wave(0f), 0.001f)
        assertTrue(AlphabetMath.wave(1f) < 1f && AlphabetMath.wave(1f) > AlphabetMath.wave(2f))
        assertEquals(AlphabetMath.wave(-1.5f), AlphabetMath.wave(1.5f), 0.001f)
        assertEquals(0f, AlphabetMath.wave(4f), 0.001f)
    }

    @Test
    fun aShortTrackShowsTheLettersThatFitAtTheirOwnSpacing() {
        // 26 letters 20px apart, on a track with room for five of them.
        assertEquals(5, AlphabetMath.fitting(track = 110f, column = 520f, count = 26))
        assertEquals(26, AlphabetMath.fitting(track = 900f, column = 520f, count = 26))
        assertEquals(1, AlphabetMath.fitting(track = 5f, column = 520f, count = 26))
        assertEquals(0, AlphabetMath.fitting(track = 100f, column = 520f, count = 0))
    }

    @Test
    fun aScreenReadersStepGoesOneLetterOnAndStopsAtTheEnds() {
        assertEquals(3, AlphabetMath.step(from = 2, by = 1, count = 5))
        assertEquals(1, AlphabetMath.step(from = 2, by = -1, count = 5))
        assertEquals(4, AlphabetMath.step(from = 4, by = 1, count = 5))
        assertEquals(0, AlphabetMath.step(from = 0, by = -1, count = 5))
        // No letter yet: the first, either way.
        assertEquals(0, AlphabetMath.step(from = -1, by = 1, count = 5))
        assertEquals(0, AlphabetMath.step(from = -1, by = -1, count = 5))
    }
}
