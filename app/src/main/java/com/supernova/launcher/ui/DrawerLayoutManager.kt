package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

// The drawer list's layout: a grid, one column wide for the list style,
// whose scrollbar adds up real rows. RecyclerView's own estimate takes the
// average height per item on screen and multiplies it out, so the frequent
// row - one item, two rows tall - and a short last row each shifted it as
// they came and went, and the fast scrollbar's thumb jumped. Here each row
// is measured as it is laid out and remembered (ScrollRows), and the scroll
// position is the rows above the top one plus how far that one has gone.
// The ends come out exact whatever a row never seen is guessed at: at the
// top nothing is above, and at the bottom the same guess is in the total.
// Nebula: isLetter: whether the item there is a letter's heading.
class DrawerLayoutManager(
    context: Context,
    spanCount: Int,
    private val isLetter: (Int) -> Boolean = { false }
) : GridLayoutManager(context, spanCount) {

    private val rows = ScrollRows()
    // Every change to the items or the columns ends in a layout pass, and
    // the children on screen match the rows grouped after it; in between,
    // they still match the old ones.
    private var regroup = true
    private var rowsWidth = 0

    // Nebula: where the rows stand while they leave room (DrawerGrow), how much
    // of the list's foot is covered then, and how far down the last layout
    // moved them. Moved in the layout itself and not by padding, which the
    // rows' height is shared out of (DrawerController.gridRowsHeight). Undone
    // first, so the grid lays out as it does at the top.
    var grow = DrawerGrow.TOP
    var covered: () -> Int = { 0 }
    private var pushed = 0

    // Nebula: whether the last item is the page's foot (the favorites row at
    // the bottom of the first page), which stands at the end of the room
    // however few rows are over it. Moved as the rows are.
    var foot: (Int) -> Boolean = { false }
    private var footChild: View? = null
    private var footPushed = 0

    override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
        footChild?.takeIf { it.parent != null }?.offsetTopAndBottom(-footPushed)
        offsetChildrenVertical(-pushed)
        super.onLayoutChildren(recycler, state)
        val first = getChildAt(0)
        val last = getChildAt(childCount - 1)
        // Some not laid out are out of sight: there are more than fit.
        val whole = first != null && last != null && childCount == state.itemCount
        footChild = last?.takeIf { whole && foot(getPosition(it)) }
        val footPx = footChild?.let(::getDecoratedMeasuredHeight) ?: 0
        val room = height - paddingTop - paddingBottom - footPx
        val rows = if (first == null || last == null) 0 else getDecoratedBottom(last) - getDecoratedTop(first) - footPx
        pushed = if (whole) grow.push(room, rows, covered()) else 0
        offsetChildrenVertical(pushed)
        footPushed = (room - covered() - rows - pushed).coerceAtLeast(0)
        footChild?.offsetTopAndBottom(footPushed)
    }

    override fun onLayoutCompleted(state: RecyclerView.State?) {
        super.onLayoutCompleted(state)
        regroup = true
    }

    override fun computeVerticalScrollRange(state: RecyclerView.State): Int {
        if (syncRows() == null) return 0
        return paddingTop + rows.total + paddingBottom
    }

    override fun computeVerticalScrollExtent(state: RecyclerView.State): Int =
        if (childCount == 0) 0 else height

    override fun computeVerticalScrollOffset(state: RecyclerView.State): Int {
        val top = syncRows() ?: return 0
        val params = top.layoutParams as RecyclerView.LayoutParams
        val row = rows.rowOf(params.viewLayoutPosition)
        return (rows.top(row) + paddingTop - (getDecoratedTop(top) - params.topMargin)).coerceAtLeast(0)
    }

    // Puts the list `offset` down from its top by the same rows the
    // scrollbar reads, so a thumb dragged there lands the list where the
    // thumb is. Takes effect on the next layout pass.
    fun scrollToOffset(offset: Int) {
        syncRows()
        if (rows.rowCount == 0) return
        val row = rows.rowAt(offset)
        scrollToPositionWithOffset(rows.firstPosition(row), rows.top(row) - offset)
    }

    // How far down the list the row holding `position` starts.
    fun offsetOf(position: Int): Int {
        syncRows()
        if (rows.rowCount == 0) return 0
        return rows.top(rows.rowOf(position))
    }

    // Nebula: how tall the rows holding the items from `from` up to `until`
    // are together (LetterPlace).
    fun heightOf(from: Int, until: Int): Int {
        syncRows()
        if (rows.rowCount == 0 || until <= from) return 0
        return rows.top(rows.rowOf(until - 1) + 1) - rows.top(rows.rowOf(from))
    }

    // Brings the rows up to date with the items and measures the ones laid
    // out; returns the topmost child, null when there is none.
    private fun syncRows(): View? {
        if (regroup) {
            regroup = false
            rows.group(itemCount, spanCount, isLetter) { spanSizeLookup.getSpanSize(it) }
        }
        if (width != rowsWidth) {
            rowsWidth = width
            rows.forgetHeights()
        }
        var top: View? = null
        var topPosition = Int.MAX_VALUE
        for (index in 0 until childCount) {
            val child = getChildAt(index) ?: continue
            val params = child.layoutParams as RecyclerView.LayoutParams
            val position = params.viewLayoutPosition
            if (!params.isItemRemoved && position in 0 until rows.itemCount) {
                val height = getDecoratedMeasuredHeight(child) + params.topMargin + params.bottomMargin
                rows.record(rows.rowOf(position), height)
                if (position < topPosition) {
                    topPosition = position
                    top = child
                }
            }
        }
        return top
    }
}
