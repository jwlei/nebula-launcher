package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// I1: a fold is a head row over its rows, one level deeper, so it ends
// where they end and the rows after it are the page's own again.
class SettingsFoldTest {

    private fun toggle(title: Int) = SettingItem.Toggle(title, get = { false }, set = {})

    @Test
    fun itsRowsSitOneLevelUnderItsHead() {
        val already = toggle(R.string.badge_size).nested()
        val rows = listOf(toggle(R.string.badges), already)
        val fold = SettingsFold.of(R.string.padding_margins, summary = { null }, rows = rows)

        val head = fold.first() as SettingItem.Row
        assertTrue(head.look.folds)
        assertTrue(head.look.tappable)
        assertEquals(0, head.nestLevel)
        assertEquals(listOf(1, 2), fold.drop(1).map { it.nestLevel })
    }

    @Test
    fun aLabelTakesNoTapsAndIsNoSearchResult() {
        val label = SettingsFold.label(R.string.dock_spacing_icons) as SettingItem.Row
        assertTrue(label.look.label)
        assertFalse(label.look.tappable)
        assertEquals(1, label.nestLevel)
    }
}
