package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

// A row whose switch the page hides moves up a level, so it is not taken for
// one of the row before it.
class ShownNestsTest {

    private fun toggle(title: Int, level: Int = 0) =
        SettingItem.Toggle(title, get = { false }, set = {}).nested(level)

    // The App drawer's: Padding and margins over a bar, then Icon labels over
    // Custom labels and that one's rows.
    private val padding = toggle(1)
    private val bar = toggle(2, level = 1)
    private val labels = toggle(3)
    private val custom = toggle(4, level = 1)
    private val size = toggle(5, level = 2)
    private val rows = listOf(padding, bar, labels, custom, size)

    private fun depths(shown: List<SettingItem>) = shownNests(rows, shown).let { depths -> shown.map(depths::getValue) }

    @Test
    fun aRowSitsAsDeepAsItIsNested() = assertEquals(listOf(0, 1, 0, 1, 2), depths(rows))

    @Test
    fun rowsOfAHiddenSwitchMoveUpALevel() = assertEquals(listOf(0, 1, 0, 1), depths(rows - labels))

    // Folded away, the bar is over nothing: the rest stay as they are.
    @Test
    fun aHiddenRowWithNoneUnderItChangesNothing() = assertEquals(listOf(0, 0, 1, 2), depths(rows - bar))
}
