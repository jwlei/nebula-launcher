package com.supernova.launcher.ui.settings

import androidx.core.graphics.ColorUtils

// Nebula: the coloured block that says "these rows belong to this one", in
// one place for every way a row opens others: a switch, a row or a kind on
// Theme over its nested rows (SettingItem.nested), an Advanced accordion
// over its own, and the Icon labels card. The row they belong to is the
// block's head, in a stronger tint than the rows inside, which are indented
// under its name. A head inside a block starts a block of its own there.
// SettingsGroupDecoration draws them. All sizes are in dp.
object SettingsBlocks {

    const val SIDE_DP = 8
    const val CORNER_DP = 16

    // Over and under a block. With the card's own inset, or the next
    // block's margin, it comes to the 8dp there is at the sides.
    const val MARGIN_DP = 4

    private const val BODY_TINT = 0.07f
    private const val HEAD_TINT = 0.23f

    // Where a row's text starts: 16dp in, or past the 40dp tile.
    private const val ROW_START_DP = 16
    private const val TILE_DP = 56
    private const val HEAD_SHIFT_DP = 4
    private const val INDENT_DP = 16

    // Where a row sits: inside how many blocks (tray), and whether it heads
    // one more.
    class Place(val tray: Int, val head: Boolean = false) {
        val blocks: Int get() = tray + if (head) 1 else 0
    }

    // What a row's indent depends on: its place, whether it leads with a
    // tile, and whether it lines up with the tiled rows' text without one.
    class Shape(val place: Place, val tile: Boolean = false, val pastTiles: Boolean = false)

    // The colours of a block at level (1 the outermost) on a card of card,
    // tinted toward accent: each level in is a step stronger.
    fun body(card: Int, accent: Int, level: Int): Int = ColorUtils.blendARGB(card, accent, BODY_TINT * level)

    fun head(card: Int, accent: Int, level: Int): Int =
        ColorUtils.blendARGB(card, accent, HEAD_TINT + BODY_TINT * (level - 1))

    // How many blocks a row sits inside: its own nesting, and one more while
    // it is one of an open accordion's rows.
    fun depth(nestLevel: Int, underAccordion: Boolean): Int = nestLevel + if (underAccordion) 1 else 0

    // Whether the block at level starts on the row: its head does, or the
    // first of its rows where the head isn't on the page.
    fun opens(row: Place, above: Place, level: Int): Boolean = level > row.tray || level > above.blocks

    // Whether it ends on the row, over one that is not inside it.
    fun closes(level: Int, below: Place): Boolean = level > below.tray

    // A line only between two plain rows of the same block or card: a block
    // is set off by its own colour and margin.
    fun divided(row: Place, below: Place): Boolean = !row.head && !below.head && row.tray == below.tray

    // The room over a row that starts a block, and under one that ends some:
    // 8dp from each to the one around it, and the margin under the outermost.
    fun gapOver(row: Place, above: Place): Int = if (row.head || row.tray > above.blocks) MARGIN_DP else 0

    fun gapUnder(row: Place, below: Place): Int {
        val closing = row.blocks - below.tray
        return if (closing > 0) closing * SIDE_DP - MARGIN_DP else 0
    }

    // How far the block at level reaches under the row: over the ones that
    // end inside it, and over all of the gap where it goes on.
    fun reach(row: Place, below: Place, level: Int): Int =
        if (closes(level, below)) (row.blocks - level) * SIDE_DP else gapUnder(row, below)

    // Each row's start padding. A head keeps its text 4dp in from the card's
    // plain rows; what it heads starts under its name, past its tile or an
    // indent in; a head in there lines up with the rows beside it, though
    // its block stands 8dp further in.
    fun starts(rows: List<Shape>): List<Int> {
        // What the rows at each depth start at, set by the head over them.
        val under = ArrayList<Int>()
        return rows.map { row ->
            val plain = if (row.pastTiles) ROW_START_DP + TILE_DP else ROW_START_DP
            while (under.size > row.place.tray) under.removeAt(under.lastIndex)
            while (under.size < row.place.tray) under.add(plain)
            val beside = under.lastOrNull()
            if (!row.place.head) return@map beside ?: plain
            val start = if (beside == null) plain - HEAD_SHIFT_DP else beside - SIDE_DP
            under.add(start + if (row.tile) TILE_DP else INDENT_DP)
            start
        }
    }
}
