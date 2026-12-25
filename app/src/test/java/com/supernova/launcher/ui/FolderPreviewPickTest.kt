package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPreviewPickTest {

    private val apps = ('a'..'l').map(Char::toString)

    @Test
    fun aGridPreviewIsTheWindowsTopLeftCorner() {
        // A three-column window: a b c / d e f / ...
        assertEquals(
            listOf("a", "b", "d", "e"),
            FolderPreviewPick.shown(apps.take(9), 3, FolderPreviewStyle.GRID, prioritizeFirst = false, limit = 9)
        )
        assertEquals(
            listOf("a", "b", "c", "e", "f", "g", "i", "j", "k"),
            FolderPreviewPick.shown(apps, 4, FolderPreviewStyle.GRID_3X3, prioritizeFirst = false, limit = 9)
        )
    }

    @Test
    fun aWindowNoWiderThanTheTileReadsStraightIn() {
        assertEquals(
            listOf("a", "b", "c", "d"),
            FolderPreviewPick.shown(apps.take(4), 2, FolderPreviewStyle.GRID, prioritizeFirst = false, limit = 9)
        )
        // Three apps in a three-column window: the tile holds them all.
        assertEquals(
            listOf("a", "b", "c"),
            FolderPreviewPick.shown(apps.take(3), 3, FolderPreviewStyle.GRID, prioritizeFirst = false, limit = 9)
        )
    }

    @Test
    fun otherStylesTakeTheFirstApps() {
        assertEquals(
            apps.take(9),
            FolderPreviewPick.shown(apps, 4, FolderPreviewStyle.LINE, prioritizeFirst = false, limit = 9)
        )
    }

    @Test
    fun autoGridIsATwoByTwoUpToFourApps() {
        for (count in 1..4) assertEquals(FolderPreviewStyle.GRID, FolderPreviewPick.autoGrid(count))
        for (count in 5..12) assertEquals(FolderPreviewStyle.GRID_3X3, FolderPreviewPick.autoGrid(count))
        assertEquals(apps.take(4), auto(4, windowColumns = 2))
        // One row of four is still all four.
        assertEquals(apps.take(4), auto(4, windowColumns = 4))
        assertEquals(apps.take(5), auto(5, windowColumns = 3))
        assertEquals(listOf("a", "b", "c", "e", "f", "g", "i", "j", "k"), auto(12, windowColumns = 4))
    }

    // The drawable picks the grid from what it is given, so it must be given
    // enough to come to the same one.
    @Test
    fun autoGridIsDrawnAsTheGridItWasPickedFor() {
        for (count in 1..12) for (columns in 1..12) {
            val shown = auto(count, columns)
            assertEquals(
                "$count apps, $columns columns",
                FolderPreviewPick.autoGrid(count), FolderPreviewPick.autoGrid(shown.size)
            )
        }
    }

    private fun auto(count: Int, windowColumns: Int) = FolderPreviewPick.shown(
        apps.take(count), windowColumns, FolderPreviewStyle.GRID_AUTO, prioritizeFirst = false, limit = 9
    )

    @Test
    fun aStyleTakesNoMoreThanItDraws() {
        fun shown(style: FolderPreviewStyle) =
            FolderPreviewPick.shown(apps, 4, style, prioritizeFirst = false, limit = 9)
        assertEquals(listOf("a", "b"), shown(FolderPreviewStyle.FIRST_IN_FRONT))
        assertEquals(listOf("a", "b", "c"), shown(FolderPreviewStyle.FIRST_ABOVE))
        assertEquals(apps.take(5), shown(FolderPreviewStyle.RING_FIVE))
        assertEquals(apps.take(4), shown(FolderPreviewStyle.FIRST_BESIDE))
        assertEquals(apps.take(6), shown(FolderPreviewStyle.FIRST_CORNER))
        assertEquals(apps.take(6), shown(FolderPreviewStyle.FIRST_ARC))
        assertEquals(apps.take(9), shown(FolderPreviewStyle.HALO))
        assertEquals(apps.take(2), shown(FolderPreviewStyle.FIRST_BADGE))
        assertEquals(apps.take(5), shown(FolderPreviewStyle.TWO_OVER_THREE))
        assertEquals(apps.take(3), shown(FolderPreviewStyle.CAROUSEL))
        assertEquals(apps.take(4), shown(FolderPreviewStyle.PILE))
        assertEquals(apps.take(5), shown(FolderPreviewStyle.TRAIL))
    }

    // Nine for every arrangement but the one that draws more, each app in
    // turn: its cells are no corner of the window.
    @Test
    fun gridInAGridIsGivenSixteen() {
        for (style in FolderPreviewStyle.entries) {
            val nested = style == FolderPreviewStyle.GRID_NESTED
            assertEquals("$style", if (nested) 16 else 9, FolderPreviewPick.limit(style, prioritizeFirst = false))
            assertEquals("$style", 9, FolderPreviewPick.limit(style, prioritizeFirst = true))
        }
        val many = (1..20).toList()
        for (columns in 1..6) for (count in 1..20) {
            val shown = FolderPreviewPick.shown(
                many.take(count), columns, FolderPreviewStyle.GRID_NESTED, prioritizeFirst = false,
                limit = FolderPreviewPick.limit(FolderPreviewStyle.GRID_NESTED, prioritizeFirst = false)
            )
            assertEquals(many.take(minOf(count, 16)), shown)
        }
    }

    // A first app drawn large shows four: it and the next three (#289).
    @Test
    fun prioritizedFirstTakesFour() {
        assertEquals(
            apps.take(4),
            FolderPreviewPick.shown(apps, 4, FolderPreviewStyle.GRID, prioritizeFirst = true, limit = 9)
        )
    }

    // Which styles a Large folder draws its first app's Large copy for.
    @Test
    fun theFirstIsBigWhereItCanTakeOverHalfTheIcon() {
        assertTrue(FolderPreviewPick.firstIsBig(FolderPreviewStyle.STACK, prioritizeFirst = false))
        assertTrue(FolderPreviewPick.firstIsBig(FolderPreviewStyle.FIRST_IN_FRONT, prioritizeFirst = false))
        assertTrue(FolderPreviewPick.firstIsBig(FolderPreviewStyle.FIRST_ABOVE, prioritizeFirst = false))
        assertTrue(FolderPreviewPick.firstIsBig(FolderPreviewStyle.FIRST_BADGE, prioritizeFirst = false))
        assertTrue(FolderPreviewPick.firstIsBig(FolderPreviewStyle.FIRST_CORNER, prioritizeFirst = false))
        assertTrue(FolderPreviewPick.firstIsBig(FolderPreviewStyle.GRID, prioritizeFirst = true))
        assertFalse(FolderPreviewPick.firstIsBig(FolderPreviewStyle.GRID, prioritizeFirst = false))
        assertFalse(FolderPreviewPick.firstIsBig(FolderPreviewStyle.RADIAL, prioritizeFirst = false))
        assertFalse(FolderPreviewPick.firstIsBig(FolderPreviewStyle.GRID_NESTED, prioritizeFirst = false))
        assertFalse(FolderPreviewPick.firstIsBig(FolderPreviewStyle.RING_FIVE, prioritizeFirst = false))
    }
}
