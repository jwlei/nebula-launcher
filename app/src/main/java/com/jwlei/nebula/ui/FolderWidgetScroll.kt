package com.jwlei.nebula.ui

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.widget.FolderWidgetSettings
import kotlin.math.abs

// Nebula: the way to a Folder widget's icons that don't fit, as an open
// folder has it (FolderScroll): scrolled or a page at a time, up and down or
// sideways, each page filled row by row. Where every icon shows, nothing
// scrolls: a swipe over the widget is then the home screen's.
internal class FolderWidgetScroll(private val list: BoundedRecyclerView) {

    // Its stack turns on swipes up and down (HostedContent.sideways).
    var sideways = false
    var settings = FolderWidgetSettings()

    val way: FolderScroll get() = settings.moves(sideways)

    val dotsUnder: Boolean get() = FolderScrollHint.dotsUnder(settings.hint, way)

    private val columns = Columns(list.context)
    private val slop = ViewConfiguration.get(list.context).scaledTouchSlop
    private val pages: PagedGridLayoutManager? get() = list.layoutManager as? PagedGridLayoutManager

    // Where it is scrolled to, for a new layout to start from: the first of
    // the icons in view, and how far up its row is (0 or less). On pages, the
    // first icon of the page, and how much of that page is scrolled past.
    class Place(val icon: Int, val offset: Int = 0, val past: Float = 0f) {

        // The page to start from: a whole one, but for pages that are
        // scrolled, which rest between two as well.
        fun page(perPage: Int, paged: Boolean): Float = icon / perPage + if (paged) 0f else past

        companion object {
            fun on(page: Float, perPage: Int) = Place(page.toInt() * perPage, past = page - page.toInt())
        }
    }

    val place: Place
        get() {
            pages?.let { return Place.on(it.page, it.perPage) }
            val icon = columns.findFirstVisibleItemPosition().coerceAtLeast(0)
            return Place(icon, columns.findViewByPosition(icon)?.top ?: 0)
        }

    init {
        list.layoutManager = columns
        list.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            private var downX = 0f

            // On from the first or the last page, a swipe is the home
            // screen's: taken here, the list doesn't start on it, and the
            // home pages are free to.
            override fun onInterceptTouchEvent(list: RecyclerView, ev: MotionEvent): Boolean {
                if (ev.actionMasked == MotionEvent.ACTION_DOWN) downX = ev.x
                val dx = ev.x - downX
                val resting = across && list.scrollState == RecyclerView.SCROLL_STATE_IDLE
                return resting && abs(dx) > slop && !turns(dx)
            }
        })
    }

    private val across: Boolean get() = pages?.canScrollHorizontally() == true

    // Whether a swipe that way (dx < 0: left) brings more of it.
    fun turns(dx: Float): Boolean = across && list.canScrollHorizontally(if (dx < 0f) 1 else -1)

    // page: the room the icons have, a page's size.
    fun lay(grid: FolderWidgetGrid, page: FolderWidgetGrid.Box, from: Place, smooth: Boolean) {
        list.clearOnScrollListeners()
        list.onFlingListener = null
        val way = way
        if (grid.scrolls && way != FolderScroll.VERTICAL) {
            list.layoutManager = PagedGridLayoutManager(grid.columns, grid.rows, way.vertical).apply {
                startPage = from.page(perPage, way.paged)
            }
            if (way.paged) settleOnPages(if (way.vertical) page.height else page.width, way.vertical, smooth)
        } else {
            if (list.layoutManager !== columns) list.layoutManager = columns
            columns.spanCount = grid.columns
            columns.scrolls = grid.scrolls
            columns.scrollToPositionWithOffset(from.icon, from.offset)
        }
        wearHint(settings.hint.takeIf { grid.scrolls }, way.vertical)
    }

    private fun settleOnPages(length: Int, vertical: Boolean, smooth: Boolean) =
        attachColumnPaging(list, length, smooth, PagingAxis(list, vertical)) { page, count ->
            list.announceForAccessibility(list.context.getString(R.string.page_desc, page + 1, count))
        }

    // What the list does itself of the hint; the rest is drawn over it
    // (FolderHintMarks).
    private fun wearHint(hint: FolderHint?, vertical: Boolean) {
        val fade = if (hint != null && hint.fadeDp > 0) list.context.dp(FADE_DP) else 0
        list.fadeTop = if (vertical) fade else 0
        list.fadeBottom = list.fadeTop
        list.fadeSides = if (vertical) 0 else fade
        list.strip = list.context.dp(hint?.stripDp ?: 0)
    }

    private class Columns(context: Context) : GridLayoutManager(context, 1) {
        var scrolls = false
        override fun canScrollVertically(): Boolean = scrolls && super.canScrollVertically()
    }

    private companion object {
        // Shorter than an open folder's: a widget may be one row high.
        const val FADE_DP = 16
    }
}
