package com.supernova.launcher.ui

import kotlin.math.min

// Nebula: the Columns follow page effect. The page holds still and its columns
// cross the screen one after another, like a train: each sets off a little
// after the one before it, the next page's after the last of this one.
// Swiped back, the last column leads.
//
// One train over both pages, not one on each: with both pages' first columns
// setting off together, the new page's first lay over the old one's last for
// most of the swipe.
internal object PageColumns : ItemEffect {

    // How far behind the column before it a column is, as a part of the
    // swipe, and the most a whole page's are behind together: past six
    // columns they follow closer, or the first would shoot across.
    private const val LAG = 0.06f
    private const val MOST_LAG = 0.36f

    fun lag(columns: Int): Float = min(LAG, MOST_LAG / columns)

    // Where a column is, in page widths from its own place.
    fun shift(column: Float, columns: Int, position: Float): Float {
        val lag = lag(columns)
        val place = column.coerceIn(0f, columns - 1f)
        // The swipe has every column of both pages across by its end.
        val swipe = 1f + lag * (2 * columns - 1)
        return if (position <= 0f) {
            -crossed(-position * swipe - lag * place)
        } else {
            1f - crossed((1f - position) * swipe - lag * (columns + place))
        }
    }

    private fun crossed(way: Float): Float = way.coerceIn(0f, 1f)

    // A widget or a large icon goes with its first column.
    override fun place(item: ItemPlace, position: Float, into: ItemSpot) {
        into.x = shift(item.column, item.columns, position)
        into.scale = 1f
        into.alpha = 1f
    }
}
