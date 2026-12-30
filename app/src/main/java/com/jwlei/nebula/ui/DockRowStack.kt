package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: how tall the dock's rows are, the bottom one first, and the gap
// between them (DockGridLayout). The gap is under a row, so the bottom one has
// none, and a folded dock is as tall as one with only its rows; a row with
// nothing laid out in it takes no gap either. Pure, for tests.
internal class DockRowStack(rows: Int) {
    private val heights = IntArray(rows)

    var gap = 0

    fun clear() = heights.fill(0)

    // At least as tall as this, for one of its slots.
    fun fit(row: Int, height: Int) {
        heights[row] = maxOf(heights[row], height)
    }

    // A row with the gap under it.
    fun tall(row: Int): Int = heights[row] + gapUnder(row)

    // The bottom `rows`, and all over `row`, gaps included.
    fun lowest(rows: Int): Int = (0 until rows).sumOf(::tall)

    fun over(row: Int): Int = (row + 1 until heights.size).sumOf(::tall)

    // From the foot of `row` to the top of the last of `count` rows from it up.
    fun span(row: Int, count: Int): Int =
        (row until (row + count).coerceAtMost(heights.size)).sumOf(::tall) - gapUnder(row)

    private fun gapUnder(row: Int): Int = if (row > 0 && heights[row] > 0) gap else 0

    companion object {
        // Row spacing as set, in dp, over the room the icons have themselves.
        fun gapDp(prefs: LauncherPrefs): Int =
            (SurfaceSpacing.of(prefs, SurfaceId.DOCK).gap ?: 0).coerceIn(0, SurfaceSpacing.PADDING_MAX)
    }
}
