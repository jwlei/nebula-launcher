package com.supernova.launcher.ui.settings.preview

// Nebula: how much of the letters' rows Search by index's preview shows in
// the room a page has for them.
internal object IndexCut {

    // Of a tile's side, the least and the most of the next row that shows: an
    // edge, over where its letters start.
    private const val EDGE_LEAST = 0.16f
    private const val EDGE_MOST = 0.26f

    // Whole rows, then the edge of the next where one fits: how tall that is.
    // The first row is always whole.
    fun shown(rows: Int, side: Int, gap: Int, room: Int): Int {
        val step = side + gap
        val all = rows * step - gap
        val whole = (1 until rows).lastOrNull { it * step + side * EDGE_LEAST <= room }
        return when {
            all <= room -> all
            whole == null -> side
            else -> minOf(whole * step + (side * EDGE_MOST).toInt(), room)
        }
    }
}
