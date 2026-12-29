package com.supernova.launcher.ui

import android.animation.ObjectAnimator

// Nebula: where the menu scrolls to as a fold in it opens or closes, in pixels
// down its rows. Pure, for tests.
internal object FoldScroll {

    // from: where it stood before the fold opened. fold: the top of the row
    // that was tapped and the foot of the last one under it. room: what shows
    // of the menu, rows: all of it. edge: what the scroll hint takes at each
    // end. No further than it takes to show them all, and never past the row
    // tapped, when there is no room for all.
    fun to(from: Int, fold: IntRange, room: Int, rows: Int, edge: Int): Int = from
        .coerceAtLeast(fold.last + edge - room)
        .coerceAtMost(fold.first - edge)
        .coerceIn(0, (rows - room).coerceAtLeast(0))
}

// Nebula: scrolls the menu there with its next layout.
internal class FoldGlide(private val menu: MenuScroller, private val speed: Float) {

    // The fold just opened or closed, until then.
    var turned: MenuFolds.Turned? = null

    private var glide: ObjectAnimator? = null

    // Where it is to stand in a menu this tall, once measured; null with no
    // fold turned. Closed, it goes back exactly, though the row tapped was
    // under the hint.
    fun target(room: Int): Int? = turned?.let { fold ->
        val rows = menu.getChildAt(0)
        val span = MenuCutRow.top(fold.head, rows)..MenuCutRow.top(fold.last, rows) + fold.last.measuredHeight
        val edge = if (fold.last === fold.head) 0 else menu.verticalFadingEdgeLength
        FoldScroll.to(fold.from, span, room, rows.measuredHeight, edge)
    }

    fun laidOut() {
        val to = target(menu.height) ?: return
        turned = null
        glide?.cancel()
        if (speed == 0f) return menu.scrollTo(0, to)
        glide = ObjectAnimator.ofInt(menu, "scrollY", to).apply {
            duration = (Motion.SHORT_MS * speed).toLong()
            interpolator = Motion.OUT
            start()
        }
    }
}
