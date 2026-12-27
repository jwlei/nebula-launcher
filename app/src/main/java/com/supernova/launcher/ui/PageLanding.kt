package com.supernova.launcher.ui

import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SnapHelper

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
        recycler.onFlingListener = object : RecyclerView.OnFlingListener() {
            override fun onFling(velocityX: Int, velocityY: Int): Boolean =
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
