package com.supernova.launcher.ui

import androidx.recyclerview.widget.RecyclerView

// Nebula: out of FolderPopup, as a Folder widget pages the same way
// (FolderWidgetScroll).
//
// Horizontal folders page by the viewport: a whole page of columns per
// swipe, settling with its columns square to the edges. PagerSnapHelper
// centred a single column instead, so with an even column count the
// tiles at both edges were cut in half after every swipe, and a fling
// moved one column.
// onPage: the page come to rest, and how many there are.
internal fun attachColumnPaging(
    grid: RecyclerView,
    pageWidth: Int,
    smooth: Boolean,
    onPage: (page: Int, pages: Int) -> Unit
) {
    if (pageWidth <= 0) return
    val announcements = PageAnnouncements(initialPage = 0)
    fun settled(offset: Int) {
        val page = offset / pageWidth
        val pages = (grid.computeHorizontalScrollRange() + pageWidth - 1) / pageWidth
        if (announcements.select(page, pages) == PageAnnouncements.Change.TURN) onPage(page, pages)
    }
    fun snap(offset: Int, target: Int) {
        if (offset == target) {
            settled(offset)
        } else if (smooth) {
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
            val target = (if (velocityX > 0) page + 1 else page) * pageWidth
            snap(offset, target.coerceIn(0, maxOffset(grid)))
            return true
        }
    }
    grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
        override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
            if (newState != RecyclerView.SCROLL_STATE_IDLE) return
            // A drag let go without a fling settles on the nearer page.
            val offset = rv.computeHorizontalScrollOffset()
            val target = (((offset + pageWidth / 2) / pageWidth) * pageWidth).coerceIn(0, maxOffset(rv))
            snap(offset, target)
        }
    })
}
