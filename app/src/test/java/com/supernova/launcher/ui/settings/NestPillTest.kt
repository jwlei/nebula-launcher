package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

// The pill says how many rows its tap brings, not how many there are in all.
class NestPillTest {

    private fun toggle(title: Int, level: Int) =
        SettingItem.Toggle(title, get = { false }, set = {}).nested(level)

    // Icon labels: Custom labels over its four.
    private val custom = toggle(1, level = 1)
    private val four = (2..5).map { toggle(it, level = 2) }
    private val rows = listOf(custom) + four

    private fun opened(rows: List<SettingItem>, hidden: SettingItem? = null, closed: SettingItem? = custom) =
        rowsOpened(rows, { it !== hidden }, { it === closed })

    @Test
    fun rowsAClosedSwitchKeepsAwayAreNotCounted() {
        assertEquals(1, opened(rows))
        assertEquals(2, opened(rows + toggle(6, level = 1)))
    }

    @Test
    fun theyAreCountedOnceThatSwitchIsOpen() {
        assertEquals(5, opened(rows, closed = null))
    }

    // As the page has it: a switch that doesn't show folds nothing.
    @Test
    fun aHiddenSwitchKeepsNothingAway() {
        assertEquals(4, opened(rows, hidden = custom))
    }

    // Behind an open folder: four bars, two under each place's name.
    @Test
    fun aLabelOverSomeOfThemIsNotCounted() {
        val label = SettingsFold.label(7)
        assertEquals(4, opened(listOf(label) + four.take(2) + label + four.drop(2)))
    }

    @Test
    fun aRowThatDoesNotShowIsNotCounted() {
        assertEquals(4, opened(rows, hidden = four[0], closed = null))
    }
}
