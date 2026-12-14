package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Search by index follows the drawer while it is open, redrawing no more
// than what changed.
class IndexRefreshTest {

    private val keys = listOf("A", "N")

    private fun refresh(open: String?, now: List<String> = keys, restyled: Boolean = false) =
        IndexRefresh.of(open, keys, now, restyled)

    @Test
    fun anOpenLetterUpdatesItsRowsInPlace() {
        // Its own app renamed or gone, or another letter come or gone.
        assertEquals(IndexRefresh.ROWS, refresh("N"))
        assertEquals(IndexRefresh.ROWS, refresh("N", now = listOf("A", "F", "N")))
    }

    @Test
    fun aLetterLeftWithNoAppsGoesBackToTheTiles() {
        assertEquals(IndexRefresh.TILES, refresh("N", now = listOf("A")))
        assertEquals(IndexRefresh.TILES, refresh("N", now = listOf("A"), restyled = true))
    }

    @Test
    fun theTilesRedrawOnlyForOtherLettersOrAnotherLook() {
        assertEquals(IndexRefresh.NONE, refresh(open = null))
        assertEquals(IndexRefresh.TILES, refresh(open = null, now = listOf("A", "F")))
        assertEquals(IndexRefresh.TILES, refresh(open = null, restyled = true))
    }

    @Test
    fun anotherLookKeepsTheOpenLetter() {
        assertEquals(IndexRefresh.LETTER, refresh("N", restyled = true))
    }
}
