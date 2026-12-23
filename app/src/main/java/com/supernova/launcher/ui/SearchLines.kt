package com.supernova.launcher.ui

import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.isVisible
import kotlin.math.abs

// Nebula: the empty search window's folders and apps as lines of icons, each
// a row of the list, which then makes and binds only the lines on screen. In
// one grid, every open bound a tile for every app on the phone (upstream
// #738).
internal object SearchLines {

    // Spare lines the list keeps, a screenful: a letter typed takes every
    // line away, and deleting it brings them back without inflating one. A
    // little over the most rows the drawer fits in a screen
    // (GridLimits.DRAWER_ROWS_BIG), whose tiles these are. Only lines that
    // were on screen are ever kept, so most phones hold far fewer.
    const val SPARE = 24

    class Line<F, A>(val folders: List<F>, val apps: List<A>)

    // Folders first, then the apps straight after them on the same line.
    fun <F, A> cut(folders: List<F>, apps: List<A>, columns: Int): List<Line<F, A>> {
        val wide = columns.coerceAtLeast(1)
        val lead = folders.size
        val count = lead + apps.size
        return (0 until count step wide).map { start ->
            val end = minOf(start + wide, count)
            Line(
                folders.subList(minOf(start, lead), minOf(end, lead)),
                apps.subList(maxOf(start - lead, 0), maxOf(end - lead, 0))
            )
        }
    }

    // The tile an arrow key lands on as it comes into a grid from above or
    // below: the list hands focus to a line it has just scrolled in as a
    // whole, which would give it to the line's first tile, or its last. Null
    // for any other direction. x: the middle of the tile left.
    fun entered(grid: ViewGroup, direction: Int, x: Int): View? {
        if (direction != View.FOCUS_DOWN && direction != View.FOCUS_UP) return null
        val tiles = grid.children.filter { it.isVisible }.toList()
        val at = nearest(tiles.map { it.top to (it.left + it.right) / 2 }, direction == View.FOCUS_DOWN, x)
        return tiles.getOrNull(at)
    }

    // Among tiles as (top, middle): the nearest to x in the top row going
    // down, in the bottom row going up. -1 with none.
    fun nearest(tiles: List<Pair<Int, Int>>, down: Boolean, x: Int): Int {
        val row = (if (down) tiles.minOfOrNull { it.first } else tiles.maxOfOrNull { it.first }) ?: return -1
        return tiles.indices.filter { tiles[it].first == row }.minBy { abs(tiles[it].second - x) }
    }
}
