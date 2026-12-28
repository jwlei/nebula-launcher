package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.view.ViewGroup

// Nebula: cells on the columns of a row where some share one: each as wide as
// its columns, from the row's top, a later one over an earlier one, which is
// also the order the touch goes through them. The drawer dock's row holds one
// of these while entries lie over each other (FrequentAppsRowView.bindLabeled).
@SuppressLint("ViewConstructor") // Only ever made in code.
class ColumnLayers(context: Context, private val columns: Int) : ViewGroup(context) {

    class Cell(val column: Int, val span: Int) : LayoutParams(MATCH_PARENT, WRAP_CONTENT)

    init {
        // As the row round it: an icon's shadow falls outside its cell.
        clipChildren = false
        clipToPadding = false
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        var height = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            val cell = child.layoutParams as Cell
            val wide = edge(cell.column + cell.span, width) - edge(cell.column, width)
            child.measure(
                MeasureSpec.makeMeasureSpec(wide, MeasureSpec.EXACTLY),
                getChildMeasureSpec(heightMeasureSpec, 0, cell.height)
            )
            height = maxOf(height, child.measuredHeight)
        }
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            val cell = child.layoutParams as Cell
            val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
            val left = if (rtl) width - edge(cell.column + cell.span, width) else edge(cell.column, width)
            child.layout(left, 0, left + child.measuredWidth, child.measuredHeight)
        }
    }

    private fun edge(column: Int, width: Int): Int = width * column / columns
}
