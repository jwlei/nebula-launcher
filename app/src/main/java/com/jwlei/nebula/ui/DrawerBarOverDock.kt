package com.jwlei.nebula.ui

import android.view.View

// Nebula: the drawer's search bar placed Above dock (DrawerBarPlacement
// .ABOVE_DOCK). The sheet still lays the two out as for a bar under the dock,
// the dock over the list's foot and the bar's row after the list, and here
// they are drawn in each other's place: the bar up by the room the dock takes
// of the list, the dock down by the bar's height. So the list, its pages and
// the tab swipes keep the one measure of the dock they had.
internal class DrawerBarOverDock(private val bar: View, private val dock: () -> View) {

    var on = false

    // The room of the dock coming in with a tab swipe mixed into the one
    // here; null at rest.
    private var swiped: Float? = null
    private var goal = 0f
    private var sliding = false

    // dockSpace: what the shown dock takes of the list, 0 with none.
    // slideMs: how long the bar takes there, 0 at once.
    fun place(dockSpace: Int, slideMs: Long = 0L) {
        dock().translationY = if (on) bar.height.toFloat() else 0f
        val to = if (on) -(swiped ?: dockSpace.toFloat()) else 0f
        // A layout in the middle of a slide to the same place leaves it be.
        if (sliding && to == goal) return
        stop()
        goal = to
        if (slideMs <= 0L || to == bar.translationY) {
            bar.translationY = to
            return
        }
        sliding = true
        bar.animate().translationY(to).setDuration(slideMs).setInterpolator(Motion.OUT)
            .withEndAction { sliding = false }.start()
    }

    // A tab swipe, fraction of the way from a dock that takes from to one
    // that takes to: the bar goes with them.
    fun swipe(from: Int, to: Int, fraction: Float) {
        swiped = between(from, to, fraction)
        place(from)
    }

    fun settle(dockSpace: Int) {
        if (swiped == null) return
        swiped = null
        place(dockSpace)
    }

    // The bar is moved by something else: the field held at the top.
    fun stop() {
        if (!sliding) return
        sliding = false
        bar.animate().cancel()
    }

    companion object {
        fun between(from: Int, to: Int, fraction: Float): Float = from + (to - from) * fraction.coerceIn(0f, 1f)
    }
}
