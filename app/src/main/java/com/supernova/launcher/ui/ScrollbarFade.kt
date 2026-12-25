package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.os.SystemClock
import android.view.View

// Nebula: when a scrollbar that hides until it is used is in sight.
internal object ScrollbarRest {

    // How long it stays after the last use.
    const val LINGER_MS = 1000L

    // held: a finger is on the thumb. lastUse: when the list last moved or the
    // thumb was last let go of; null for not since the bar went to rest.
    fun inSight(hides: Boolean, held: Boolean, lastUse: Long?, now: Long): Boolean =
        !hides || held || msLeft(lastUse, now) > 0L

    // How long the last use still keeps it in sight.
    fun msLeft(lastUse: Long?, now: Long): Long =
        if (lastUse == null) 0L else (lastUse + LINGER_MS - now).coerceAtLeast(0L)
}

// Nebula: fades a bar (FastScrollerView's, or the long-press menu's in
// MenuScroller) in as it is used and out once it has not been for a while. The
// bar draws itself at `shade`; the view's own alpha is the drawer's, for a tab
// sliding in. held: a finger is on the thumb. durationMs: a fade's length, 0
// for none.
internal class ScrollbarFade(
    private val bar: View,
    private val held: () -> Boolean,
    private val durationMs: () -> Long
) {

    var hides = false
        set(value) {
            if (field == value) return
            field = value
            rest()
        }

    // 0 out of sight, 1 all there.
    var shade = 1f
        private set

    private var goal = 1f
    private var lastUse: Long? = null
    private var animator: ValueAnimator? = null
    private val whenDue = Runnable { follow() }

    fun used() {
        if (!hides) return
        lastUse = SystemClock.uptimeMillis()
        follow()
    }

    // As it is with nothing going on, at once: when the setting changes or the
    // view leaves its window.
    fun rest() {
        bar.removeCallbacks(whenDue)
        animator?.cancel()
        lastUse = null
        goal = if (hides) 0f else 1f
        shade = goal
        bar.invalidate()
    }

    private fun follow() {
        val now = SystemClock.uptimeMillis()
        val inSight = ScrollbarRest.inSight(hides, held(), lastUse, now)
        fadeTo(if (inSight) 1f else 0f)
        bar.removeCallbacks(whenDue)
        // Held, letting go is the next use.
        if (inSight && !held()) bar.postDelayed(whenDue, ScrollbarRest.msLeft(lastUse, now))
    }

    private fun fadeTo(target: Float) {
        if (goal == target) return
        goal = target
        animator?.cancel()
        val duration = durationMs()
        if (duration == 0L) {
            shade = target
            bar.invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(shade, target).apply {
            this.duration = duration
            interpolator = Motion.OUT
            addUpdateListener {
                shade = it.animatedValue as Float
                bar.invalidate()
            }
            start()
        }
    }
}
