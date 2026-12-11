package com.supernova.launcher.ui

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlphabetMathTest {

    private val alphabet = listOf("A", "B", "C", "D")

    @Test
    fun `numbers come first, then the alphabet, then letters only the list has`() {
        assertEquals(listOf("#", "A", "B", "C", "D", "Ж"), AlphabetMath.letters(alphabet, listOf("#", "B", "Ж")))
    }

    @Test
    fun `a list sorted Z to A turns the column upside down`() {
        assertEquals(listOf("D", "C", "B", "A", "#"), AlphabetMath.letters(alphabet, listOf("D", "A")))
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
    fun `the wave is highest under the finger and gone a few letters away`() {
        assertEquals(1f, AlphabetMath.wave(0f), 0.001f)
        assertTrue(AlphabetMath.wave(1f) < 1f && AlphabetMath.wave(1f) > AlphabetMath.wave(2f))
        assertEquals(AlphabetMath.wave(-1.5f), AlphabetMath.wave(1.5f), 0.001f)
        assertEquals(0f, AlphabetMath.wave(4f), 0.001f)
    }
}
