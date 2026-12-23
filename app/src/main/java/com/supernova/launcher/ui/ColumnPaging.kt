package com.supernova.launcher.ui

import androidx.recyclerview.widget.RecyclerView

// Nebula: shared by FolderPopup and a Folder widget (FolderWidgetScroll).
// Horizontal folders page by the viewport: a whole page of columns per
// swipe, settling with its columns square to the edges. PagerSnapHelper
// centres a single column instead: an even column count cut the tiles at
// both edges in half after every swipe, and a fling moved one column.
// onPage: the page come to rest, and how many there are. Again for a screen
// reader's swipe past the first or last one (EdgeSwipe).
internal fun attachColumnPaging(
    grid: RecyclerView,
    pageWidth: Int,
    smooth: Boolean,
    onPage: (page: Int, pages: Int) -> Unit
) {
    if (pageWidth <= 0) return
    val announcements = PageAnnouncements(initialPage = 0)
    val edge = EdgeSwipe()
    fun settled(offset: Int, pastEdge: Boolean = false) {
        val page = offset / pageWidth
        val pages = (grid.computeHorizontalScrollRange() + pageWidth - 1) / pageWidth
        val turned = announcements.select(page, pages) == PageAnnouncements.Change.TURN
        if (turned || (pastEdge && EdgeSwipe.repeats(page, pages, EdgeSwipe.exploring(grid.context)))) {
            onPage(page, pages)
        }
    }
    fun snap(offset: Int, target: Int) {
        if (smooth) {
            grid.smoothScrollBy(target - offset, 0)
        } else {
            // An instant fling or snap need not send another idle callback.
            grid.scrollBy(target - offset, 0)
            if (grid.computeHorizontalScrollOffset() == target) settled(target)
        }
    }
    fun maxOffset(rv: RecyclerView) =
        (rv.computeHorizontalScrollRange() - rv.computeHorizontalScrollExtent()).coerceAtLeast(0)
    grid.onFlingListener = object : RecyclerView.OnFlingListener() {
        override fun onFling(velocityX: Int, velocityY: Int): Boolean {
            val offset = grid.computeHorizontalScrollOffset()
            val page = offset / pageWidth
            val target = ((if (velocityX > 0) page + 1 else page) * pageWidth).coerceIn(0, maxOffset(grid))
            if (offset != target) snap(offset, target)
            // With nothing left to animate the drag ends here: RecyclerView
            // leaves that to this listener, and a list still dragging takes
            // the next tap for its own and never reports the next swipe.
            if (offset == target || !smooth) grid.stopScroll()
            return true
        }
    }
    grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
        override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) = edge.scrolled(dx)

        override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
            val pastEdge = edge.endedAt(newState)
            if (newState != RecyclerView.SCROLL_STATE_IDLE) return
            // A drag let go without a fling settles on the nearer page.
            val offset = rv.computeHorizontalScrollOffset()
            val target = (((offset + pageWidth / 2) / pageWidth) * pageWidth).coerceIn(0, maxOffset(rv))
            if (offset == target) settled(offset, pastEdge) else snap(offset, target)
        }
    })
}
