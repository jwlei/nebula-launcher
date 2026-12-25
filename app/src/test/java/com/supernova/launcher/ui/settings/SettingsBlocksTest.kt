package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.settings.SettingsBlocks.Place
import com.supernova.launcher.ui.settings.SettingsBlocks.Shape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// An open setting and the rows under it: what is tinted, where hairlines go,
// and how far in the rows' text starts.
class SettingsBlocksTest {

    private val plain = Place(0)
    private val open = Place(0, open = true)
    private val row = Place(1)
    private val innerOpen = Place(1, open = true)
    private val innerRow = Place(2)

    @Test
    fun onlyAnOpenSettingAndItsRowsAreTinted() {
        assertFalse(plain.tinted)
        assertTrue(open.tinted)
        assertTrue(row.tinted)
    }

    @Test
    fun aLineStandsBetweenRowsNothingElseSetsApart() {
        assertTrue(SettingsBlocks.divided(plain, plain))
        assertTrue(SettingsBlocks.divided(row, row))
        // After a group inside the group, whose end has no tint to show it.
        assertTrue(SettingsBlocks.divided(innerRow, row))
    }

    @Test
    fun noLineWhereTheTintOrAnIndentShowsIt() {
        assertFalse(SettingsBlocks.divided(open, row))
        assertFalse(SettingsBlocks.divided(innerOpen, innerRow))
        assertFalse(SettingsBlocks.divided(row, plain))
        assertFalse(SettingsBlocks.divided(plain, open))
    }

    // Darken and Darken in, then Blur: one line, between the pairs.
    @Test
    fun noLineOverARowThatGoesOnFromTheOneAbove() {
        val goesOn = Place(1, goesOn = true)
        assertFalse(SettingsBlocks.divided(row, goesOn))
        assertTrue(SettingsBlocks.divided(goesOn, row))
        assertFalse(SettingsBlocks.divided(plain, Place(0, goesOn = true)))
        // Dock pages, Loop dock pages and Remember dock page: three as one.
        assertFalse(SettingsBlocks.divided(goesOn, goesOn))
    }

    @Test
    fun twoOpenSettingsInARowAreKeptApart() {
        assertTrue(SettingsBlocks.meets(row, open))
        assertFalse(SettingsBlocks.divided(row, open))
        assertFalse(SettingsBlocks.meets(row, innerOpen))
        assertFalse(SettingsBlocks.meets(plain, open))
    }

    @Test
    fun rowsStartUnderTheNameOfTheirSetting() {
        val panels = listOf(Shape(0, head = true, icon = true), Shape(1), Shape(1), Shape(0))
        assertEquals(listOf(16, 64, 64, 16), SettingsBlocks.starts(panels))
        val twoLevels = listOf(Shape(0, head = true), Shape(1), Shape(1, head = true), Shape(2), Shape(1))
        assertEquals(listOf(16, 32, 32, 48, 32), SettingsBlocks.starts(twoLevels))
    }

    @Test
    fun aRowWithNoIconLinesUpWithThoseThatHaveOne() {
        assertEquals(listOf(16, 64), SettingsBlocks.starts(listOf(Shape(0, icon = true), Shape(0, pastIcons = true))))
    }

    @Test
    fun rowsThatComeTogetherSlideTogether() {
        assertEquals(listOf(0..2, 3..3), FoldPlaces.runs(listOf(3, 4, 5, 9)))
        assertEquals(emptyList(), FoldPlaces.runs(emptyList()))
    }
}
