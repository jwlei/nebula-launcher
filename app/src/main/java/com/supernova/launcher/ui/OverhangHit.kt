package com.supernova.launcher.ui

import android.view.View

// Nebula: which widget is under a point past its page's cells (OverhangHold).
object OverhangHit {

    // A view's place on the screen; its right and bottom edges are outside.
    data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {

        fun holds(x: Int, y: Int): Boolean = x in left until right && y in top until bottom

        companion object {
            fun of(view: View): Box = view.screenRect().let { Box(it.left, it.top, it.right, it.bottom) }
        }
    }

    // widgets: in the order they are drawn, so the last one there is on top.
    // None inside the cells, where a widget gets its own touches, nor on
    // one of the bars over the page.
    fun <T> at(x: Int, y: Int, cells: Box, widgets: List<Pair<T, Box>>, bars: List<Box>): T? = when {
        cells.holds(x, y) || bars.any { it.holds(x, y) } -> null
        else -> widgets.lastOrNull { (_, box) -> box.holds(x, y) }?.first
    }
}
