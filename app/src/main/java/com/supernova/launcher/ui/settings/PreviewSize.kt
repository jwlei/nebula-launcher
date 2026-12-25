package com.supernova.launcher.ui.settings

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View.MeasureSpec
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.supernova.launcher.R
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.settings.preview.PreviewPane
import com.supernova.launcher.ui.settings.preview.PreviewRoom

// Nebula: how tall the preview over a page's rows is: folded to a strip
// (PreviewFold), at rest, or enlarged. A tap on an open preview enlarges it,
// where it has more to show than its room at rest lets it (PreviewRoom), and
// another makes it small again; so does a fold, or another page.
internal class PreviewSize(
    private val pane: PreviewPane,
    // A bar on the page is held: the preview keeps its size, or the bar would
    // move under the finger.
    private val held: () -> Boolean,
    private val durationMs: (Long) -> Long
) {
    // The most the preview takes at rest and enlarged.
    private var rest = PreviewRoom.NO_LIMIT
    private var large = PreviewRoom.NO_LIMIT
    private var enlarged = false
        set(value) {
            field = value
            pane.enlarged = value
        }
    private val room: Int get() = if (enlarged) large else rest

    private var folded = false
    private var running: ValueAnimator? = null

    // What a screen reader says a tap does now, 0 for nothing.
    private var tapSaid = 0

    val moving: Boolean get() = running?.isRunning == true

    init {
        pane.onTap = ::resize
        pane.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> if (!moving) sayTap() }
    }

    // The room the page's preview has.
    fun fit(rest: Int, large: Int) {
        this.rest = rest
        this.large = large
        if (!moving) pane.room = room
    }

    // Open at once, at rest.
    fun reset() {
        running?.cancel()
        folded = false
        enlarged = false
        settle(ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    fun foldTo(height: Int) {
        folded = true
        enlarged = false
        animateTo(height)
    }

    fun open() {
        folded = false
        animateTo(openHeight, then = ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    val openHeight: Int
        get() {
            val width = MeasureSpec.makeMeasureSpec(pane.width, MeasureSpec.EXACTLY)
            pane.measure(width, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            return pane.measuredHeight
        }

    private fun resize() {
        if (folded || moving || held()) return
        if (!enlarged && !grows()) return
        enlarged = !enlarged
        pane.room = room
        open()
    }

    private fun grows(): Boolean =
        PreviewRoom.grows(pane.height, pane.whole, large, pane.resources.displayMetrics.density)

    // A screen reader, and a keyboard, have the tap while it does anything.
    private fun sayTap() {
        val preview = pane.getChildAt(0) ?: return
        val label = when {
            folded -> 0
            enlarged -> R.string.preview_make_smaller
            grows() -> R.string.preview_enlarge
            else -> 0
        }
        if (label == tapSaid) return
        tapSaid = label
        val click = AccessibilityActionCompat.ACTION_CLICK
        if (label == 0) {
            preview.setOnClickListener(null)
            preview.isClickable = false
            ViewCompat.removeAccessibilityAction(preview, click.id)
        } else {
            preview.setOnClickListener { resize() }
            ViewCompat.replaceAccessibilityAction(preview, click, pane.context.getString(label), null)
        }
    }

    private fun animateTo(height: Int, then: Int = height) {
        running?.cancel()
        val ms = durationMs(DURATION_MS)
        if (ms <= 0L || !pane.isLaidOut) {
            settle(then)
            return
        }
        pane.resizing = enlarged || pane.height > rest
        running = ValueAnimator.ofInt(pane.height, height).apply {
            duration = ms
            // Nebula: it is on screen and only changes size.
            interpolator = Motion.MOVE
            // Between its two sizes the preview grows and shrinks with its
            // card; from its size at rest a fold cuts it off.
            addUpdateListener {
                val now = it.animatedValue as Int
                pane.room = maxOf(now, rest)
                setHeight(now)
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (running === animation) settle(then)
                }
            })
            start()
        }
    }

    private fun settle(height: Int) {
        pane.resizing = false
        pane.room = room
        setHeight(height)
    }

    private fun setHeight(height: Int) {
        val params = pane.layoutParams
        if (params.height == height) return
        params.height = height
        pane.layoutParams = params
    }

    companion object {
        const val DURATION_MS = Motion.MEDIUM_MS
    }
}
