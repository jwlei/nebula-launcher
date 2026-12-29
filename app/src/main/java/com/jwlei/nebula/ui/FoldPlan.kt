package com.jwlei.nebula.ui

// Nebula: how the long-press menu has a group of rows that go under one (Add
// to). alone: the only one, an action like the others, as a row to open just
// that would be a tap for nothing. under: two or more, which open under a row,
// or under one icon with the actions as icons. Pure, for tests.
internal class FoldPlan private constructor(rows: List<NebulaPopupMenu.Fold.Row>, private val icons: Boolean) {

    val alone: NebulaPopupMenu.Fold.Row? = rows.singleOrNull()
    val under: List<NebulaPopupMenu.Fold.Row> = if (rows.size > 1) rows.toList() else emptyList()

    // The short name only under the group's own, which an icon doesn't show.
    fun words(row: NebulaPopupMenu.Fold.Row): CharSequence =
        if (icons || row === alone) row.full else row.label

    companion object {
        fun of(rows: List<NebulaPopupMenu.Fold.Row>, icons: Boolean) = FoldPlan(rows, icons)
    }
}
