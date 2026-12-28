package com.supernova.launcher.ui

import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup

// Nebula: the outline round the drawer dock's cell, or the tab, a let-go now
// would land in, drawn over the drawer (host): the same for a drag along the
// dock (DrawerDockDrag) and one that brings an item to it (DrawerReorderDrag).
class DropOutline(private val host: ViewGroup) {

    private val shape = GradientDrawable().apply {
        cornerRadius = host.context.dp(RADIUS_DP).toFloat()
        setStroke(host.context.dp(STROKE_DP), COLOR)
        setColor(FILL)
    }

    // Round a rect on the screen; the drag's picture stays over it.
    fun show(onScreen: Rect, picture: Drawable?) {
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        shape.bounds = Rect(onScreen).apply { offset(-hostAt[0], -hostAt[1]) }
        listOfNotNull(shape, picture).forEach {
            host.overlay.remove(it)
            host.overlay.add(it)
        }
    }

    fun hide() = host.overlay.remove(shape)

    companion object {
        private const val RADIUS_DP = 14
        private const val STROKE_DP = 2
        private const val COLOR = 0x99FFFFFF.toInt()
        private const val FILL = 0x22FFFFFF

        // A column of the dock's row of cells, or span of them, on the screen.
        fun columnRect(row: View, columns: Int, column: Int, span: Int = 1): Rect {
            val rowAt = IntArray(2).also(row::getLocationOnScreen)
            val width = (row.width - row.paddingLeft - row.paddingRight) / columns
            val left = rowAt[0] + row.paddingLeft + column * width
            return Rect(left, rowAt[1], left + width * span, rowAt[1] + row.height)
        }
    }
}
