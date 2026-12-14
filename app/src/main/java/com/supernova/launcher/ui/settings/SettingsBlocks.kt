package com.supernova.launcher.ui.settings

import androidx.core.graphics.ColorUtils

// Nebula: how a settings page says "these rows belong to this one", in one
// place for every way a row opens others: a switch, a row or a kind on Theme
// over its nested rows (SettingItem.nested), an Advanced accordion over its
// own, and the Icon labels card. Folded, the row is as plain as the rest of
// its card; open, it and its rows are one block, tinted from edge to edge of
// the card, the rows indented under its name. A group inside an open group
// shows by its indent alone, so colour only ever means "this is open".
// SettingsGroupDecoration draws the blocks. All sizes are in dp.
object SettingsBlocks {

    private const val TINT = 0.17f

    // Where a row's text starts: 16dp in, or past its icon.
    private const val ROW_START_DP = 16
    private const val ICON_DP = 48
    private const val INDENT_DP = 16

    // Where a row sits: inside how many groups (depth), and whether it is
    // an open group's own row.
    class Place(val depth: Int, val open: Boolean = false) {
        val tinted: Boolean get() = open || depth > 0
    }

    // What a row's indent depends on: its depth, whether rows belong to it,
    // whether it leads with an icon, and whether, without one, it lines up
    // with the text of the rows that do.
    class Shape(val depth: Int, val head: Boolean = false, val icon: Boolean = false, val pastIcons: Boolean = false)

    // An open block's colour on a card, tinted toward accent; how far in
    // (0 to 1) while it opens or closes.
    fun tint(card: Int, accent: Int, openness: Float): Int = ColorUtils.blendARGB(card, accent, TINT * openness)

    // How many groups a row sits inside: its own nesting, and one more while
    // it is one of an open accordion's rows.
    fun depth(nestLevel: Int, underAccordion: Boolean): Int = nestLevel + if (underAccordion) 1 else 0

    // A line between two rows, where neither the tint nor an indent already
    // sets them apart: not where a block starts or ends on the card, nor
    // between a row and the first one under it.
    fun divided(row: Place, below: Place): Boolean =
        row.tinted == below.tinted && below.depth <= row.depth && !meets(row, below)

    // Two open blocks one after the other: a strip of card keeps them apart.
    fun meets(row: Place, below: Place): Boolean = row.tinted && below.open && below.depth == 0

    // Each row's start padding: a group's rows start under its name, past
    // its icon or an indent in.
    fun starts(rows: List<Shape>): List<Int> {
        // What the rows at each depth start at, set by the row over them.
        val under = ArrayList<Int>()
        return rows.map { row ->
            val plain = if (row.pastIcons) ROW_START_DP + ICON_DP else ROW_START_DP
            while (under.size > row.depth) under.removeAt(under.lastIndex)
            while (under.size < row.depth) under.add(plain)
            val start = under.lastOrNull() ?: plain
            if (row.head) under.add(start + if (row.icon) ICON_DP else INDENT_DP)
            start
        }
    }
}
