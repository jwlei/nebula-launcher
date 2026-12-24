package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import com.supernova.launcher.R
import kotlin.math.roundToInt

// Both the grid and shortcut rows need the icon width after fitting the
// drawer's icon into the space between item_drawer_app's side paddings.
internal fun View.searchIconBox(cell: Int, requested: Int): Int {
    val room = (cell - 2 * resources.getDimensionPixelSize(R.dimen.space_xs)).coerceAtLeast(1)
    val size = requested.takeIf { it > 0 }
        ?: (AppDrawerAdapter.TILE_ICON_DP * resources.displayMetrics.density).roundToInt()
    return minOf(size, room)
}

// A fixed-column grid of equal-width cells, wrapping its rows' heights (or
// a child's own height, when its layout params set one). The
// search window's app tiles use it in place of a nested RecyclerView: a
// query yields a handful of tiles and the zero state a few dozen, so there
// is nothing to recycle and everything to gain from a layout that knows its
// width at measure time.
// Nebula: the zero state, every app on the phone, is a grid for each line of
// icons instead, which the list recycles (SearchLines).
class SearchGridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    // The full drawer icon size. An inset window can have narrower cells.
    var iconSizePx = 0

    var columns: Int = 4
        set(value) {
            field = value.coerceAtLeast(1)
            requestLayout()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val cell = ((width - paddingLeft - paddingRight) / columns).coerceAtLeast(1)
        val box = searchIconBox(cell, iconSizePx)
        var total = 0
        var rowHeight = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == View.GONE) continue
            child.findViewById<View>(R.id.appIcon)?.layoutParams?.let {
                it.width = box
                it.height = box
            }
            val fixed = child.layoutParams?.height ?: 0
            child.measure(
                MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY),
                if (fixed > 0) {
                    MeasureSpec.makeMeasureSpec(fixed, MeasureSpec.EXACTLY)
                } else {
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                }
            )
            rowHeight = maxOf(rowHeight, child.measuredHeight)
            if ((index + 1) % columns == 0 || index == childCount - 1) {
                total += rowHeight
                rowHeight = 0
            }
        }
        setMeasuredDimension(width, total + paddingTop + paddingBottom)
    }

    // Nebula: rows from the bottom up, the first row lowest: in the search
    // window that grows up from its field (SearchGrowUp).
    var bottomUp: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // Nebula: an arrow key into a line just scrolled in keeps its column.
    override fun onRequestFocusInDescendants(direction: Int, previouslyFocusedRect: Rect?): Boolean {
        val tile = previouslyFocusedRect?.let { SearchLines.entered(this, direction, it.centerX()) }
        return tile?.requestFocus(direction) == true ||
            super.onRequestFocusInDescendants(direction, previouslyFocusedRect)
    }

    // Each row's height and top, kept from one layout to the next.
    private var heights = IntArray(0)
    private var tops = IntArray(0)

    private fun clearRows(count: Int) {
        if (heights.size == count) {
            heights.fill(0)
        } else {
            heights = IntArray(count)
            tops = IntArray(count)
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val cell = ((r - l - paddingLeft - paddingRight) / columns).coerceAtLeast(1)
        clearRows((childCount + columns - 1) / columns)
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility != View.GONE) {
                heights[index / columns] = maxOf(heights[index / columns], child.measuredHeight)
            }
        }
        var top = paddingTop
        for (row in if (bottomUp) heights.indices.reversed() else heights.indices) {
            tops[row] = top
            top += heights[row]
        }
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == View.GONE) continue
            val column = index % columns
            val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) {
                r - l - paddingRight - (column + 1) * cell
            } else paddingLeft + column * cell
            val rowTop = tops[index / columns]
            child.layout(left, rowTop, left + child.measuredWidth, rowTop + child.measuredHeight)
        }
    }
}
