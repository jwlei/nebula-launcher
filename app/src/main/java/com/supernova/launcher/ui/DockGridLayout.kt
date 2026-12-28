package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.core.view.children
import androidx.core.view.isNotEmpty
import com.supernova.launcher.R
import com.supernova.launcher.data.DockRows

// Nebula: the dock bar, its slots in rows once the dock has more than one
// (DockRows); with one it is a plain horizontal LinearLayout. The slots stay
// direct children in rank order, so everything that walks them (the drop
// lookup, the drag's reveal, the settle) keeps working; the first `columns`
// are the bottom row, the next ones the row above it. A settings preview has
// every slot the dock can have, hidden past its size: those take no place.
// A slot with a widget in it (tag_dock_span, a Span) is laid out over the
// cells the widget takes, to the right of its own and up from it; the slots
// of those cells stay in their places, invisible, so each rank still has its
// box (DockSpans).
class DockGridLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : DockBar(context, attrs) {

    var columns: Int = 1
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    var rows: Int = 1
        set(value) {
            val held = value.coerceIn(1, DockRows.MAX)
            if (field == held) return
            field = held
            requestLayout()
        }

    // The most rows laid out, the bottom ones: a settings preview with too
    // little room leaves the others out (DockPreviewColumn), setting this
    // while it measures. How tall the rows are, as last measured.
    var mostRows: Int = DockRows.MAX
    val rowsTall: List<Int> get() = rowHeights.take(rows)

    // Each row's height, bottom row first; kept, as measuring runs often.
    private val rowHeights = IntArray(DockRows.MAX)

    // How many cells across and up a slot is laid out over.
    class Span(val x: Int, val y: Int)

    private fun spanOf(child: View): Span? = child.getTag(R.id.tag_dock_span) as? Span

    private val gridded: Boolean get() = isNotEmpty() && (rows > 1 || children.any { spanOf(it) != null })

    // A slot's own cell on screen: its box, or for a slot laid out over
    // several cells the bottom-left one of them.
    fun cellOnScreen(slot: View): android.graphics.Rect {
        val at = IntArray(2).also(slot::getLocationOnScreen)
        val span = spanOf(slot)
        val width = slot.width / (span?.x ?: 1).coerceAtLeast(1)
        val height = slot.height / (span?.y ?: 1).coerceAtLeast(1)
        val bottom = at[1] + slot.height
        return android.graphics.Rect(at[0], bottom - height, at[0] + width, bottom)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (!gridded) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val cols = columns.coerceAtLeast(1)
        val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        rowHeights.fill(0)
        // Each row as tall as its tallest slot, then every slot made exactly
        // its row's height, as the single row's MATCH_PARENT slots are.
        // A slot over several cells asks for no height of its own: it takes
        // what its rows come to.
        forEachShown { i, child ->
            val row = rowOf(i, cols)
            if (spanOf(child) == null) {
                child.measure(MeasureSpec.makeMeasureSpec(cellWidth(i % cols, width), MeasureSpec.EXACTLY), unspecified)
                rowHeights[row] = maxOf(rowHeights[row], child.measuredHeight)
            }
            rowHeights[row] = maxOf(rowHeights[row], child.minimumHeight)
        }
        forEachShown { i, child ->
            val span = spanOf(child)
            val column = i % cols
            val row = rowOf(i, cols)
            val across = cellLeft((column + (span?.x ?: 1)).coerceAtMost(cols), width) - cellLeft(column, width)
            val up = (row until (row + (span?.y ?: 1)).coerceAtMost(rowHeights.size)).sumOf { rowHeights[it] }
            child.measure(
                MeasureSpec.makeMeasureSpec(across, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(up, MeasureSpec.EXACTLY)
            )
        }
        val height = rowHeights.sum() + paddingTop + paddingBottom
        setMeasuredDimension(
            resolveSize(width, widthMeasureSpec),
            resolveSize(maxOf(height, suggestedMinimumHeight), heightMeasureSpec)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        if (!gridded) {
            super.onLayout(changed, l, t, r, b)
            return
        }
        val cols = columns.coerceAtLeast(1)
        val width = r - l
        forEachShown { i, child ->
            // Row 0 at the bottom: the rows above it come first from the top.
            // A slot over several rows starts at the top of the highest.
            val row = (rowOf(i, cols) + (spanOf(child)?.y ?: 1) - 1).coerceAtMost(rowHeights.size - 1)
            var top = paddingTop
            for (above in row + 1 until rowHeights.size) top += rowHeights[above]
            val left = cellLeft(i % cols, width)
            child.layout(left, top, left + child.measuredWidth, top + child.measuredHeight)
        }
    }

    // The slots drawn, numbered among themselves.
    private inline fun forEachShown(action: (Int, View) -> Unit) {
        val most = columns.coerceAtLeast(1) * mostRows
        var shown = 0
        for (c in 0 until childCount) {
            val child = getChildAt(c)
            if (child.visibility != GONE && shown < most) action(shown++, child)
        }
    }

    private fun rowOf(index: Int, cols: Int): Int = (index / cols).coerceAtMost(rowHeights.size - 1)

    // The columns split the width as equal weights would, the leftover
    // pixels spread across them.
    private fun cellLeft(column: Int, width: Int): Int {
        val inner = width - paddingLeft - paddingRight
        return paddingLeft + inner * column / columns.coerceAtLeast(1)
    }

    private fun cellWidth(column: Int, width: Int): Int = cellLeft(column + 1, width) - cellLeft(column, width)
}
