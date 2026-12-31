package com.jwlei.nebula.ui

import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.roundToInt

// The horizontally paged folder grid: pages of `columns` x `rows` side by
// side, each filled row by row, as the folder's preview reads its members.
// A horizontal GridLayoutManager fills column by column, so the same folder
// read across in its preview and down in its window. Cells are the page's
// width over `columns` and its height over `rows`; a tile centres across
// its cell and sits at its top, so icons line up whatever their labels.
// Only the pages in view are laid out.
// Nebula: vertical, the pages are one under the other and turn up and down.
// A layout manager's own functions, for each way it can turn.
@Suppress("TooManyFunctions")
class PagedGridLayoutManager(
    private val columns: Int,
    rows: Int,
    private val vertical: Boolean = false
) : RecyclerView.LayoutManager() {

    // Nebula: an open folder's change as its apps come and go (FolderPopup).
    // Up and down, a page is then of another height: it stays on the one
    // that has the first app in view, as the same px are between two pages.
    var rows: Int = rows
        set(value) {
            if (field == value) return
            if (vertical) startPage = (page.roundToInt() * field / value).toFloat()
            field = value
            requestLayout()
        }

    // How far the grid is scrolled; a reorder or a removal leaves it be, so
    // the page in view stays in view.
    private var offset = 0

    // Nebula: the page the next layout opens on (FolderPlace), or the last
    // one if there are fewer now. A page, not px: its width may have changed.
    // Between two of them for pages that are scrolled.
    var startPage: Float? = null

    // Nebula: the page it is on, with how much of it is scrolled past: 1.6 is
    // most of the way from the second to the third.
    val page: Float get() = startPage ?: if (pageLength > 0) offset / pageLength.toFloat() else 0f

    val perPage: Int get() = columns * rows
    private val pageWidth: Int get() = width - paddingLeft - paddingRight
    private val pageHeight: Int get() = height - paddingTop - paddingBottom
    private val cellWidth: Int get() = pageWidth / columns
    private val cellHeight: Int get() = pageHeight / rows

    // A page's length the way the pages turn.
    private val pageLength: Int get() = if (vertical) pageHeight else pageWidth

    override fun generateDefaultLayoutParams(): RecyclerView.LayoutParams =
        RecyclerView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    override fun canScrollHorizontally(): Boolean = !vertical

    override fun canScrollVertically(): Boolean = vertical

    override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
        if (state.itemCount == 0 || pageLength <= 0) {
            removeAndRecycleAllViews(recycler)
            offset = 0
            return
        }
        startPage?.let { offset = (it * pageLength).roundToInt() }
        startPage = null
        offset = offset.coerceIn(0, maxOffset(state.itemCount))
        fill(recycler, state.itemCount)
    }

    override fun scrollHorizontallyBy(dx: Int, recycler: RecyclerView.Recycler, state: RecyclerView.State): Int =
        if (vertical) 0 else scrollBy(dx, recycler, state)

    override fun scrollVerticallyBy(dy: Int, recycler: RecyclerView.Recycler, state: RecyclerView.State): Int =
        if (vertical) scrollBy(dy, recycler, state) else 0

    private fun scrollBy(by: Int, recycler: RecyclerView.Recycler, state: RecyclerView.State): Int {
        val next = if (pageLength > 0) (offset + by).coerceIn(0, maxOffset(state.itemCount)) else offset
        val moved = next - offset
        if (moved != 0) {
            offset = next
            fill(recycler, state.itemCount)
            // Tiles scrolled out of view go back to the pool; after a layout
            // RecyclerView does this itself, animating the ones that leave.
            recycler.scrapList.toList().forEach { holder -> recycler.recycleView(holder.itemView) }
        }
        return moved
    }

    override fun computeHorizontalScrollOffset(state: RecyclerView.State): Int = if (vertical) 0 else offset

    override fun computeHorizontalScrollExtent(state: RecyclerView.State): Int = if (vertical) 0 else pageLength

    override fun computeHorizontalScrollRange(state: RecyclerView.State): Int = if (vertical) 0 else range(state)

    override fun computeVerticalScrollOffset(state: RecyclerView.State): Int = if (vertical) offset else 0

    override fun computeVerticalScrollExtent(state: RecyclerView.State): Int = if (vertical) pageLength else 0

    override fun computeVerticalScrollRange(state: RecyclerView.State): Int = if (vertical) range(state) else 0

    private fun range(state: RecyclerView.State): Int =
        if (state.itemCount == 0) 0 else maxOffset(state.itemCount) + pageLength

    // The last page's start: one page length per page after the first.
    private fun maxOffset(itemCount: Int): Int =
        if (perPage == 0) 0 else ((itemCount - 1).coerceAtLeast(0) / perPage) * pageLength

    // Every tile on a page that shows any part of the viewport, at its cell.
    private fun fill(recycler: RecyclerView.Recycler, itemCount: Int) {
        detachAndScrapAttachedViews(recycler)
        val firstPage = offset / pageLength
        val lastPage = (offset + pageLength - 1) / pageLength
        val first = firstPage * perPage
        val last = ((lastPage + 1) * perPage).coerceAtMost(itemCount) - 1
        for (position in first..last) {
            val view = recycler.getViewForPosition(position)
            addView(view)
            place(view, position)
        }
    }

    private fun place(view: View, position: Int) {
        val page = position / perPage
        val inPage = position % perPage
        val turned = page * pageLength - offset
        val cellLeft = paddingLeft + (inPage % columns) * cellWidth + if (vertical) 0 else turned
        val cellTop = paddingTop + (inPage / columns) * cellHeight + if (vertical) turned else 0
        measureChildWithMargins(view, 0, 0)
        val w = getDecoratedMeasuredWidth(view)
        val left = cellLeft + (cellWidth - w) / 2
        layoutDecoratedWithMargins(view, left, cellTop, left + w, cellTop + getDecoratedMeasuredHeight(view))
    }
}
