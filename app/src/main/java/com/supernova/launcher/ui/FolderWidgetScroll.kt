package com.supernova.launcher.ui

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import kotlin.math.abs

// Nebula: the way to a Folder widget's icons that don't fit: up and down, or
// sideways a page at a time, each page filled row by row as an open folder's
// is. Sideways is for a widget in a stack that turns on swipes up and down
// (HostedContent.sideways). Where every icon shows, nothing scrolls: a swipe
// over the widget is then the home screen's.
internal class FolderWidgetScroll(private val list: EdgeFadeRecyclerView) {

    var sideways = false

    // Whether an edge with more icons past it fades (FolderWidgetSettings
    // .scrollHint).
    var hint = true

    private val columns = Columns(list.context)
    private val slop = ViewConfiguration.get(list.context).scaledTouchSlop
    private val pages: PagedGridLayoutManager? get() = list.layoutManager as? PagedGridLayoutManager

    // Where it is scrolled to, for a new layout to start from: the first of
    // the icons in view, and how far up its row is (0 or less).
    class Place(val icon: Int, val offset: Int = 0)

    val place: Place
        get() {
            val page = pages
            val icon = if (page != null) {
                list.computeHorizontalScrollOffset() / list.width.coerceAtLeast(1) * page.perPage
            } else {
                columns.findFirstVisibleItemPosition().coerceAtLeast(0)
            }
            return Place(icon, if (page == null) columns.findViewByPosition(icon)?.top ?: 0 else 0)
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
                val resting = pages != null && list.scrollState == RecyclerView.SCROLL_STATE_IDLE
                return resting && abs(dx) > slop && !turns(dx)
            }
        })
    }

    // Whether a swipe that way (dx < 0: left) brings another page.
    fun turns(dx: Float): Boolean = pages != null && list.canScrollHorizontally(if (dx < 0f) 1 else -1)

    // width: the list's, a page's.
    fun lay(grid: FolderWidgetGrid, width: Int, from: Place, smooth: Boolean) {
        list.clearOnScrollListeners()
        list.onFlingListener = null
        val paged = sideways && grid.scrolls
        if (paged) {
            list.layoutManager = PagedGridLayoutManager(grid.columns, grid.rows).apply {
                startPage = from.icon / perPage
            }
            attachColumnPaging(list, width, smooth) { page, count ->
                list.announceForAccessibility(list.context.getString(R.string.page_desc, page + 1, count))
            }
        } else {
            if (list.layoutManager !== columns) list.layoutManager = columns
            columns.spanCount = grid.columns
            columns.scrolls = grid.scrolls
            columns.scrollToPositionWithOffset(from.icon, from.offset)
        }
        fade(upDown = hint && grid.scrolls && !paged, across = hint && paged)
    }

    private fun fade(upDown: Boolean, across: Boolean) {
        val edge = list.context.dp(FADE_DP)
        list.fadeTop = if (upDown) edge else 0
        list.fadeBottom = list.fadeTop
        // The platform's own fading edge, which goes by what is left to
        // scroll to, will do at the sides: the list has no padding there.
        list.isHorizontalFadingEdgeEnabled = across
        list.setFadingEdgeLength(edge)
    }

    private class Columns(context: Context) : GridLayoutManager(context, 1) {
        var scrolls = false
        override fun canScrollVertically(): Boolean = scrolls && super.canScrollVertically()
    }

    private companion object {
        // Shorter than the drawer's: a widget may be one row high.
        const val FADE_DP = 16
    }
}
