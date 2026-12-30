package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.ui.LetterGroups.Arranged
import kotlin.test.Test
import kotlin.test.assertEquals

// Which sample apps the App drawer's preview shows under its letters, and
// where the line after the first rows falls among them.
class PreviewLettersTest {

    private val a = listOf("Aa", "Ab", "Ac", "Ad")
    private val b = listOf("Ba")
    private val c = listOf("Ca", "Cb", "Cc", "Cd", "Ce")
    private val groups = groups()
    private val none = emptyList<Pair<String, Arranged<String>>>()

    // restA, restC: where the rest of those letters' apps begin.
    private fun groups(restA: Int? = null, restC: Int? = null) =
        listOf("A" to Arranged(a, restA), "B" to Arranged(b), "C" to Arranged(c, restC))

    @Test
    fun theListShowsTwoLettersInItsFewRows() {
        assertEquals(listOf("A" to Arranged(a.take(2)), "B" to Arranged(b)), PreviewLetters.rows(groups, 3))
        // A letter with few apps leaves the next one the rest of the rows.
        assertEquals(listOf("B" to Arranged(b), "C" to Arranged(c.take(2))), PreviewLetters.rows(groups.drop(1), 3))
    }

    @Test
    fun aListOfOneLetterOrNoneIsFilledWithWhatThereIs() {
        assertEquals(listOf("C" to Arranged(c.take(3))), PreviewLetters.rows(groups.takeLast(1), 3))
        assertEquals(none, PreviewLetters.rows(none, 3))
    }

    @Test
    fun theListStartsAtALetterWithItsLineInSight() {
        assertEquals(
            listOf("A" to Arranged(a.take(2), restAt = 1), "B" to Arranged(b)),
            PreviewLetters.rows(groups(restA = 1), 3)
        )
        assertEquals(listOf("C" to Arranged(c.take(3), restAt = 1)), PreviewLetters.rows(groups(restC = 1), 3))
        // Further down than the rows go, there is no line to show.
        assertEquals(PreviewLetters.rows(groups, 3), PreviewLetters.rows(groups(restA = 2, restC = 3), 3))
    }

    @Test
    fun theGridShowsALetterThatFillsItsRow() {
        assertEquals(listOf("A" to Arranged(a)), PreviewLetters.tiles(groups, 4))
        assertEquals(listOf("C" to Arranged(c)), PreviewLetters.tiles(groups, 5))
    }

    @Test
    fun withNoLetterThatFillsItTheFullestIsShown() {
        assertEquals(listOf("C" to Arranged(c)), PreviewLetters.tiles(groups, 7))
        assertEquals(none, PreviewLetters.tiles(none, 4))
    }

    @Test
    fun theGridHasASecondRowForTheLineBetweenThem() {
        assertEquals(listOf("C" to Arranged(c, restAt = 4)), PreviewLetters.tiles(groups(restC = 4), 4))
        // After a second row or later, the one row shown is all sorted.
        assertEquals(listOf("A" to Arranged(a.take(2))), PreviewLetters.tiles(groups(restC = 4), 2))
    }

    @Test
    fun aWholeScreenIsFilledWithWholeLetters() {
        // In a grid of four A and B take a row each, and C two.
        assertEquals(groups.take(1), PreviewLetters.filling(groups, rows = 1, columns = 4))
        assertEquals(groups, PreviewLetters.filling(groups, rows = 3, columns = 4))
        assertEquals(groups.take(2), PreviewLetters.filling(groups, rows = 5, columns = 1))
        assertEquals(groups, PreviewLetters.filling(groups, rows = 50, columns = 1))
        assertEquals(none, PreviewLetters.filling(none, rows = 3, columns = 4))
    }

    @Test
    fun theLinePartsALettersAppsInTwo() {
        assertEquals(listOf(listOf("Aa"), listOf("Ab", "Ac", "Ad")), PreviewLetters.parts(Arranged(a, restAt = 1)))
        assertEquals(listOf(a), PreviewLetters.parts(Arranged(a)))
    }
}
