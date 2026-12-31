package com.jwlei.nebula.ui

import androidx.recyclerview.widget.RecyclerView

// Nebula: shared by FolderPopup and a Folder widget (FolderWidgetScroll).
// Horizontal folders page by the viewport: a whole page of columns per
// swipe, settling with its columns square to the edges. PagerSnapHelper
// centres a single column instead: an even column count cut the tiles at
// both edges in half after every swipe, and a fling moved one column.
// A page's length is asked for at each swipe: an open folder's pages change
// height as its apps come and go.
// onPage: the page come to rest, and how many there are. Again for a screen
// reader's swipe past the first or last one (EdgeSwipe).
internal fun attachColumnPaging(
    grid: RecyclerView,
    smooth: Boolean,
    turns: PagingAxis = PagingAxis(grid, vertical = false),
    onPage: (page: Int, pages: Int) -> Unit
) {
    val announcements = PageAnnouncements(initialPage = 0)
    val edge = EdgeSwipe()
    fun settled(offset: Int, pastEdge: Boolean = false) {
        val pageWidth = turns.page
        val page = offset / pageWidth
        val pages = (turns.range + pageWidth - 1) / pageWidth
        val turned = announcements.select(page, pages) == PageAnnouncements.Change.TURN
        if (turned || (pastEdge && EdgeSwipe.repeats(page, pages, EdgeSwipe.exploring(grid.context)))) {
            onPage(page, pages)
        }
    }
    fun snap(offset: Int, target: Int) {
        turns.scrollBy(target - offset, smooth)
        // An instant fling or snap need not send another idle callback.
        if (!smooth && turns.offset == target) settled(target)
    }
    grid.onFlingListener = object : RecyclerView.OnFlingListener() {
        override fun onFling(velocityX: Int, velocityY: Int): Boolean {
            val pageWidth = turns.page
            if (pageWidth <= 0) return false
            val offset = turns.offset
            val page = offset / pageWidth
            val target = ((if (turns.along(velocityX, velocityY) > 0) page + 1 else page) * pageWidth)
                .coerceIn(0, turns.maxOffset)
            if (offset != target) snap(offset, target)
            // With nothing left to animate the drag ends here: RecyclerView
            // leaves that to this listener, and a list still dragging takes
            // the next tap for its own and never reports the next swipe.
            if (offset == target || !smooth) grid.stopScroll()
            return true
        }
    }
    grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
        override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) = edge.scrolled(turns.along(dx, dy))

        override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
            val pastEdge = edge.endedAt(newState)
            val pageWidth = turns.page
            if (newState != RecyclerView.SCROLL_STATE_IDLE || pageWidth <= 0) return
            // A drag let go without a fling settles on the nearer page.
            val offset = turns.offset
            val target = (((offset + pageWidth / 2) / pageWidth) * pageWidth).coerceIn(0, turns.maxOffset)
            if (offset == target) settled(offset, pastEdge) else snap(offset, target)
        }
    })
}

// Nebula: the way a grid's pages turn: sideways, or vertical, up and down,
// where a page's "width" above is its height.
internal class PagingAxis(private val grid: RecyclerView, private val vertical: Boolean) {

    val offset: Int
        get() = if (vertical) grid.computeVerticalScrollOffset() else grid.computeHorizontalScrollOffset()

    val range: Int
        get() = if (vertical) grid.computeVerticalScrollRange() else grid.computeHorizontalScrollRange()

    // A page's length: what is in view.
    val page: Int
        get() = if (vertical) grid.computeVerticalScrollExtent() else grid.computeHorizontalScrollExtent()

    val maxOffset: Int get() = (range - page).coerceAtLeast(0)

    // Of an amount across and one down, the one that goes this way.
    fun along(across: Int, down: Int): Int = if (vertical) down else across

    fun scrollBy(by: Int, smooth: Boolean) {
        val across = if (vertical) 0 else by
        val down = if (vertical) by else 0
        if (smooth) grid.smoothScrollBy(across, down) else grid.scrollBy(across, down)
    }
}
