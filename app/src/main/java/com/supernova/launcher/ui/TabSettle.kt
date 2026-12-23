package com.supernova.launcher.ui

import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import androidx.core.animation.doOnEnd

// The drawer list's settle after a tab swipe's lift (TabSwipeDrag). A press can
// hurry it to its end in a few frames (DrawerController.holdTouch): ended
// outright, the list jumps, which jitters on quick swipes in a row; left to its
// slow tail, it holds the press off the list.
internal class TabSettle(private val move: (Float) -> Unit) {

    private var animator: ValueAnimator? = null
    private var target = 0f
    private var done: (() -> Unit)? = null
    private val after = mutableListOf<() -> Unit>()

    fun start(from: Float, target: Float, durationMs: Long, interpolator: TimeInterpolator, done: () -> Unit) {
        this.target = target
        this.done = done
        run(from, durationMs, interpolator)
    }

    // The rest of the way in at most maxMs, then `then`. False when no
    // settle runs.
    fun hurry(maxMs: Long, then: () -> Unit): Boolean {
        val running = animator ?: return false
        after += then
        if (running.duration - running.currentPlayTime > maxMs) {
            run(running.animatedValue as Float, maxMs, Motion.OUT)
        }
        return true
    }

    fun end() {
        animator?.end()
    }

    private fun run(from: Float, durationMs: Long, interpolator: TimeInterpolator) {
        val replaced = animator
        val next = ValueAnimator.ofFloat(from, target).apply {
            duration = durationMs
            this.interpolator = interpolator
            addUpdateListener { move(it.animatedValue as Float) }
            // On end or cancel alike, unless a hurry has taken over.
            doOnEnd { if (animator === it) finish() }
        }
        animator = next
        replaced?.cancel()
        next.start()
    }

    private fun finish() {
        animator = null
        move(target)
        done?.also { done = null }?.invoke()
        val then = after.toList()
        after.clear()
        then.forEach { it() }
    }
}
