package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.settings.SettingsBlocks.Place
import com.supernova.launcher.ui.settings.SettingsBlocks.Shape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The coloured blocks a setting and the rows under it sit in: where each
// starts and ends, the gaps around them, where hairlines go, and how far in
// the rows' text starts.
class SettingsBlocksTest {

    private val plain = Place(0)
    private val head = Place(0, head = true)
    private val row = Place(1)
    private val innerHead = Place(1, head = true)
    private val innerRow = Place(2)

    @Test
    fun aBlockRunsFromItsHeadToItsLastRow() {
        assertTrue(SettingsBlocks.opens(head, above = plain, level = 1))
        assertFalse(SettingsBlocks.closes(level = 1, below = row))
        assertFalse(SettingsBlocks.opens(row, above = head, level = 1))
        assertTrue(SettingsBlocks.closes(level = 1, below = plain))
    }

    @Test
    fun aFoldedHeadIsAWholeBlockEvenBesideAnother() {
        assertTrue(SettingsBlocks.opens(head, above = head, level = 1))
        assertTrue(SettingsBlocks.closes(level = 1, below = head))
        assertEquals(8, SettingsBlocks.gapUnder(head, head) + SettingsBlocks.gapOver(head, head))
    }

    @Test
    fun rowsWhoseHeadIsNotOnThePageStillStartABlock() {
        assertTrue(SettingsBlocks.opens(row, above = plain, level = 1))
        assertEquals(4, SettingsBlocks.gapOver(row, above = plain))
    }

    @Test
    fun aHeadInsideABlockStartsOnlyItsOwn() {
        assertFalse(SettingsBlocks.opens(innerHead, above = row, level = 1))
        assertTrue(SettingsBlocks.opens(innerHead, above = row, level = 2))
    }

    @Test
    fun blocksEndingTogetherStandClearOfEachOther() {
        // The inner one 8dp inside the outer, the outer 4dp over the card's inset.
        assertEquals(12, SettingsBlocks.gapUnder(innerRow, below = plain))
        assertEquals(8, SettingsBlocks.reach(innerRow, below = plain, level = 1))
        assertEquals(0, SettingsBlocks.reach(innerRow, below = plain, level = 2))
    }

    @Test
    fun aBlockGoingOnCoversTheGapOfTheOneThatEnded() {
        assertEquals(4, SettingsBlocks.gapUnder(innerRow, below = row))
        assertEquals(4, SettingsBlocks.reach(innerRow, below = row, level = 1))
    }

    @Test
    fun aLineStandsOnlyBetweenPlainRowsOfTheSameBlock() {
        assertTrue(SettingsBlocks.divided(plain, plain))
        assertTrue(SettingsBlocks.divided(row, row))
        assertFalse(SettingsBlocks.divided(head, row))
        assertFalse(SettingsBlocks.divided(row, innerHead))
        assertFalse(SettingsBlocks.divided(row, plain))
    }

    @Test
    fun rowsStartUnderTheNameOfTheirHead() {
        val panels = listOf(Shape(head, tile = true), Shape(row), Shape(row))
        assertEquals(listOf(12, 68, 68), SettingsBlocks.starts(panels))
        assertEquals(listOf(12, 28, 16), SettingsBlocks.starts(listOf(Shape(head), Shape(row), Shape(plain))))
    }

    @Test
    fun aHeadInsideABlockLinesUpWithTheRowsBesideIt() {
        // Its block stands 8dp further in, which its padding gives back.
        val rows = listOf(Shape(head), Shape(row), Shape(innerHead), Shape(innerRow), Shape(row))
        assertEquals(listOf(12, 28, 20, 36, 28), SettingsBlocks.starts(rows))
    }
}
