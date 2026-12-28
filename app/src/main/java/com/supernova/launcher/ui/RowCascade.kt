package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.LinearInterpolator

// Nebula: when each row of apps comes up in the drawer's Rows rise, in ms
// from the start of the opening. Rows past LAST_ROW come with it: a list of
// one app to a row has twice a grid's, and its last ones would keep a reader
// waiting.
internal object RowTiming {
    const val RISE_DP = 28f
    const val RISE_MS = 140f
    const val FIRST_MS = 60f
    const val STEP_MS = 25f
    const val LAST_ROW = 8
    const val TOTAL_MS = FIRST_MS + STEP_MS * LAST_ROW + RISE_MS

    // How far a row has come, 0 to 1, before its curve (Motion.OUT).
    fun part(ms: Float, row: Int): Float =
        ((ms - FIRST_MS - STEP_MS * row.coerceIn(0, LAST_ROW)) / RISE_MS).coerceIn(0f, 1f)

    // Under a finger: from where the sheet's contents begin to show to the
    // sheet all the way up, so no row runs ahead of it.
    fun underPull(progress: Float): Float {
        val start = DrawerOpenCurve.CONTENT_FADE_START
        return ((progress - start) / (1f - start)).coerceIn(0f, 1f) * TOTAL_MS
    }
}

// The rows of the list in view on their way up. It works on the children the
// list has at that frame, just before it is drawn: rows are bound, recycled
// and laid out anew while the drawer opens. Only their alpha and translation
// change, so a tap lands on an app from the first frame, and all of it is put
// back as they arrive or leave the list.
internal class RowCascade(
    private val sheet: View,
    private val list: () -> ViewGroup?
) : ViewTreeObserver.OnPreDrawListener {

    private val risePx = RowTiming.RISE_DP * sheet.resources.displayMetrics.density
    private val moved = ArrayList<View>()
    private var ms = 0f
    private var animator: ValueAnimator? = null

    // Rows a caught drawer already had up don't go down again under the finger.
    private var caughtAt = 0f

    var running = false
        private set

    // A closed drawer starts to open: every row is down.
    fun begin() {
        if (!running) sheet.viewTreeObserver.addOnPreDrawListener(this)
        running = true
        ms = 0f
        caughtAt = 0f
    }

    // Stops where it is: the drawer closes, or a finger caught it.
    fun hold() {
        // Let go of first: its end listener only counts one that ran out.
        animator.also { animator = null }?.cancel()
        caughtAt = ms
    }

    fun follow(progress: Float) {
        ms = maxOf(caughtAt, RowTiming.underPull(progress))
    }

    // The rest of the way on its own time. factor: Animations.factor.
    fun play(factor: Float) {
        if (!running) return
        hold()
        val left = ((RowTiming.TOTAL_MS - ms) * factor).toLong()
        if (left <= 0L) {
            reset()
            return
        }
        animator = ValueAnimator.ofFloat(ms, RowTiming.TOTAL_MS).apply {
            duration = left
            interpolator = LinearInterpolator()
            addUpdateListener {
                ms = it.animatedValue as Float
                sheet.invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (animator === animation) reset()
                }
            })
            start()
        }
    }

    // Every row in place.
    fun reset() {
        hold()
        if (!running) return
        running = false
        sheet.viewTreeObserver.removeOnPreDrawListener(this)
        for (index in moved.indices) settle(moved[index])
        moved.clear()
    }

    override fun onPreDraw(): Boolean {
        val rows = list()
        var row = -1
        var top = Int.MIN_VALUE
        for (index in 0 until (rows?.childCount ?: 0)) {
            val child = rows?.getChildAt(index) ?: continue
            if (child.top != top) {
                top = child.top
                row++
            }
            if (child !in moved) moved.add(child)
            val shown = Motion.OUT.getInterpolation(RowTiming.part(ms, row))
            child.alpha = shown
            child.translationY = risePx * (1f - shown)
        }
        for (index in moved.indices.reversed()) {
            if (moved[index].parent === rows) continue
            settle(moved.removeAt(index))
        }
        return true
    }

    private fun settle(row: View) {
        row.alpha = 1f
        row.translationY = 0f
    }
}
