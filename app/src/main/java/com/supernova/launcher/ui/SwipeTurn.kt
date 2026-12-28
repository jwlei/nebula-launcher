package com.supernova.launcher.ui

import android.view.ViewConfiguration
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs
import kotlin.math.sign

// Nebula: where a sideways swipe over the home pages, the drawer's pages or
// its tabs goes on the lift. A finger that brings a swipe back to where it
// began is still moving as it lifts, and often a little past that spot: read
// as a fling, that turned to the page on the other side. So a fling counts
// only the way the swipe set out; past its start the other way it takes the
// distance a slow swipe does.
internal object SwipeTurn {

    // The side it goes to, as the finger moves: -1 left, 1 right, 0 back to
    // where it began. All below 0 for left: moved from the start, velocity (0
    // when too slow for a fling), setOut (SwipeSetOut). far: how much of a
    // move turns without a fling.
    fun side(moved: Float, velocity: Float, setOut: Float, far: Float): Int {
        val wentFar = abs(moved) > far
        val turns = if (velocity == 0f) {
            wentFar
        } else {
            sign(velocity) == sign(moved) && (wentFar || sign(setOut) != -sign(moved))
        }
        return if (turns) sign(moved).toInt() else 0
    }
}

// The way a finger first went from its press, once past the slop: below 0
// left, above 0 right, 0 while neither.
internal class SwipeSetOut(private val slop: Int) {
    private var downX = 0f

    var way = 0f
        private set

    fun down(x: Float) {
        downX = x
        way = 0f
    }

    fun move(x: Float) {
        if (way == 0f && abs(x - downX) > slop) way = sign(x - downX)
    }

    companion object {
        // For a pager's list, which takes a finger past the paging slop.
        fun ofPager(pages: RecyclerView) =
            SwipeSetOut(ViewConfiguration.get(pages.context).scaledPagingTouchSlop)
    }
}
