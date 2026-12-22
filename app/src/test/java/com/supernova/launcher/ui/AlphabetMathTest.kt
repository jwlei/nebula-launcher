package com.supernova.launcher.ui

import com.supernova.launcher.ui.FastScrollMath.Section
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

    private val folders = Section(SectionMark.FOLDERS, 0)

    private fun lettersFrom(position: Int, vararg labels: String) =
        labels.mapIndexed { index, label -> Section(label, position + index) }

    @Test
    fun `the folders' mark goes above the letters and the private space's below`() {
        val sections = listOf(folders) + lettersFrom(4, "#", "A", "C") + Section(SectionMark.PRIVATE, 9)
        assertEquals(listOf("FOLDERS", "#", "A", "C", "PRIVATE"), AlphabetMath.places(alphabet, sections))
    }

    @Test
    fun `the marks keep their ends when the list runs Z to A`() {
        val sections = listOf(folders) + lettersFrom(4, "D", "B", "#") + Section(SectionMark.PRIVATE, 9)
        assertEquals(listOf("FOLDERS", "D", "B", "#", "PRIVATE"), AlphabetMath.places(alphabet, sections))
    }

    @Test
    fun `without marks the column is its letters, and without letters its marks`() {
        val labels = listOf("D", "B", "A")
        assertEquals(
            AlphabetMath.letters(alphabet, labels),
            AlphabetMath.places(alphabet, lettersFrom(0, "D", "B", "A"))
        )
        val marks = listOf(folders, Section(SectionMark.PRIVATE, 3))
        assertEquals(listOf("FOLDERS", "PRIVATE"), AlphabetMath.places(alphabet, marks))
        assertEquals(emptyList<String>(), AlphabetMath.places(alphabet, emptyList()))
    }

    @Test
    fun `every place in a column with marks goes to its own section`() {
        // Dragged into an order of its own, the list has its letters in another
        // order than the column.
        val sections = listOf(folders) + lettersFrom(4, "A", "D", "B") + Section(SectionMark.PRIVATE, 9)
        val places = AlphabetMath.places(alphabet, sections)
        assertEquals(listOf("FOLDERS", "A", "B", "D", "PRIVATE"), places)
        assertArrayEquals(intArrayOf(0, 1, 3, 2, 4), AlphabetMath.targets(places, sections.map { it.label }))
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
