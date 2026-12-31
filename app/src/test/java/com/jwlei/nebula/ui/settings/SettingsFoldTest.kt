package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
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

    // On a page of its own a fold's rows are still the settings page's, and the
    // head opens it at the one asked for.
    @Test
    fun aHeadOpensItsRowsOnAPage() {
        val opened = mutableListOf<Int>()
        val rows = listOf(toggle(R.string.badges), toggle(R.string.badge_size))
        val fold = SettingsFold.onPage(R.string.home_spacing, rows) { given, at ->
            assertEquals(rows, given)
            opened += at
        }

        val head = fold.first() as SettingItem.Row
        assertFalse(head.look.folds)
        head.onClick()
        head.openAt?.invoke(R.string.badge_size)
        assertEquals(listOf(0, R.string.badge_size), opened)
        assertEquals(rows, fold.drop(1))
        assertEquals(listOf(1, 1), rows.map { it.nestLevel })
    }

    @Test
    fun aLabelTakesNoTapsAndIsNoSearchResult() {
        val label = SettingsFold.label(R.string.dock_spacing_icons) as SettingItem.Row
        assertTrue(label.look.label)
        assertFalse(label.look.tappable)
        assertEquals(1, label.nestLevel)
    }
}
