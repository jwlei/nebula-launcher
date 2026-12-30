package com.jwlei.nebula.ui

import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible

// Nebula: the drawer's search bar and tab bar where they stand over its dock
// (DrawerStack). The sheet still lays them out as for bars under the dock, the
// dock over the list's foot and the bars' rows after the list, and here they
// are drawn in each other's place: the bars up by the room the dock takes of
// the list, the dock down by the bars' height. So the list, its pages and the
// tab swipes keep the one measure of the dock they had.
internal class DrawerBarsOverDock(private val dock: () -> View) {

    // The rows over the dock, top to bottom.
    var bars: List<View> = emptyList()
        set(value) {
            if (field == value) return
            stop()
            (field - value.toSet()).forEach { it.translationY = 0f }
            field = value
        }

    // The navigation bar's room, kept outside the lowest of them (under its
    // margin): under the dock as it is drawn, not between the two.
    var navUnder = 0

    // One that is moved by something else: the field held at the top.
    var held: View? = null
        set(value) {
            if (field == value) return
            stop()
            field = value
        }

    // The room of the dock coming in with a tab swipe mixed into the one
    // here; null at rest.
    private var swiped: Float? = null
    private var goal = 0f
    private var sliding = false

    // dockSpace: what the shown dock takes of the list, 0 with none.
    // slideMs: how long the bars take there, 0 at once.
    fun place(dockSpace: Int, slideMs: Long = 0L) {
        dock().translationY = tall().toFloat()
        val moving = bars - setOfNotNull(held)
        val to = -(swiped ?: dockSpace.toFloat())
        // A layout in the middle of a slide to the same place leaves it be.
        if (sliding && to == goal) return
        stop()
        goal = to
        if (slideMs <= 0L || moving.all { it.translationY == to }) {
            moving.forEach { it.translationY = to }
            return
        }
        sliding = true
        moving.forEach { bar ->
            bar.animate().translationY(to).setDuration(slideMs).setInterpolator(Motion.OUT)
                .withEndAction { sliding = false }.start()
        }
    }

    // The rows' height with the room round them.
    private fun tall(): Int {
        val shown = bars.filter { it.isVisible }
        val rows = shown.sumOf { bar ->
            val room = bar.layoutParams as? ViewGroup.MarginLayoutParams
            bar.height + (room?.topMargin ?: 0) + (room?.bottomMargin ?: 0)
        }
        return (rows - navUnder).coerceAtLeast(0)
    }

    // A tab swipe, fraction of the way from a dock that takes from to one
    // that takes to: the bars go with them.
    fun swipe(from: Int, to: Int, fraction: Float) {
        swiped = between(from, to, fraction)
        place(from)
    }

    fun settle(dockSpace: Int) {
        if (swiped == null) return
        swiped = null
        place(dockSpace)
    }

    private fun stop() {
        if (!sliding) return
        sliding = false
        bars.forEach { it.animate().cancel() }
    }

    companion object {
        fun between(from: Int, to: Int, fraction: Float): Float = from + (to - from) * fraction.coerceIn(0f, 1f)
    }
}
