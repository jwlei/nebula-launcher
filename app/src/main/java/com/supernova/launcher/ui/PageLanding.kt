package com.supernova.launcher.ui

import android.view.MotionEvent
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SnapHelper
import kotlin.math.abs

// Nebula: a page swipe let go with animations off lands at once (#29). The
// pager brings its page to rest on a scroller of its own, which no animation
// setting reaches (Animations): this puts the page there as the finger lifts.
internal object PageLanding {

    // fling: what a fling does with animations on, as an OnFlingListener.
    fun attach(
        recycler: RecyclerView,
        snap: SnapHelper,
        animated: () -> Boolean,
        fling: (velocityX: Int, velocityY: Int) -> Boolean
    ) {
        val back = SwipeBack(recycler, snap)
        recycler.addOnItemTouchListener(back)
        recycler.onFlingListener = object : RecyclerView.OnFlingListener() {
            override fun onFling(velocityX: Int, velocityY: Int): Boolean =
                back.onFling(velocityX, animated()) ||
                    (!animated() && landFling(recycler, snap, velocityX, velocityY)) || fling(velocityX, velocityY)
        }
        // A release too slow to fling comes to rest between two pages first,
        // where the snap helper's own listener sends it on. The last listener
        // added hears first, so this one leaves that nothing to do.
        val release = Release()
        recycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (release.onState(newState) && !animated()) landNearest(recycler, snap)
            }
        })
    }

    // False where there is no page that way, or it isn't laid out.
    private fun landFling(recycler: RecyclerView, snap: SnapHelper, velocityX: Int, velocityY: Int): Boolean {
        val layout = recycler.layoutManager
        val page = layout?.findViewByPosition(snap.findTargetSnapPosition(layout, velocityX, velocityY))
            ?: return false
        scrollTo(recycler, snap.calculateDistanceToFinalSnap(layout, page))
        // Nothing else ends the drag: the list takes the fling as handled.
        recycler.stopScroll()
        return true
    }

    private fun landNearest(recycler: RecyclerView, snap: SnapHelper) {
        val layout = recycler.layoutManager ?: return
        val page = snap.findSnapView(layout) ?: return
        scrollTo(recycler, snap.calculateDistanceToFinalSnap(layout, page))
    }

    private fun scrollTo(recycler: RecyclerView, distance: IntArray?) {
        val (dx, dy) = distance ?: return
        if (dx != 0 || dy != 0) recycler.scrollBy(dx, dy)
    }

    // A swipe brought back to the page it began on goes to rest there
    // (SwipeTurn). The snap helper turns a fling to the next page its way from
    // where the pages are, and brought back they are often just past that
    // page: they follow the finger only from its slop on.
    private class SwipeBack(
        private val pages: RecyclerView,
        private val snap: SnapHelper
    ) : RecyclerView.SimpleOnItemTouchListener() {
        private val setOut = SwipeSetOut.ofPager(pages)
        private var began = RecyclerView.NO_POSITION

        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    setOut.down(e.rawX)
                    val layout = pages.layoutManager
                    began = layout?.let(snap::findSnapView)?.let(layout::getPosition) ?: RecyclerView.NO_POSITION
                }
                MotionEvent.ACTION_MOVE -> setOut.move(e.rawX)
            }
            return false
        }

        // How far that page is from its place, below 0 to the left.
        private fun moved(): Int {
            val layout = pages.layoutManager
            val page = layout?.findViewByPosition(began) ?: return 0
            return snap.calculateDistanceToFinalSnap(layout, page)?.first() ?: 0
        }

        // True when it took the fling. velocityX is the pages' own, the
        // other way from the finger's.
        fun onFling(velocityX: Int, animated: Boolean): Boolean {
            val moved = moved()
            val side = SwipeTurn.side(moved.toFloat(), -velocityX.toFloat(), setOut.way, pages.width / 2f)
            if (moved == 0 || side != 0) return false
            if (animated) {
                val density = pages.resources.displayMetrics.density
                val ms = PageFlingSettle.durationMs(abs(moved), pages.width, abs(velocityX).toFloat(), density)
                pages.smoothScrollBy(moved, 0, PageFlingSettle.QuinticOut, ms)
            } else {
                pages.scrollBy(moved, 0)
                // As landFling.
                pages.stopScroll()
            }
            return true
        }
    }

    // Tells the rest a finger leaves the pages in from the end of a settle.
    class Release {
        private var dragged = false

        // Whether the pages now rest where the finger let them go.
        fun onState(state: Int): Boolean {
            val letGo = dragged && state == RecyclerView.SCROLL_STATE_IDLE
            dragged = state == RecyclerView.SCROLL_STATE_DRAGGING
            return letGo
        }
    }
}
