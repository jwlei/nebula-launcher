package com.supernova.launcher.ui.settings

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View.MeasureSpec
import android.view.ViewGroup
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.settings.preview.PreviewPane
import com.supernova.launcher.ui.settings.preview.PreviewRoom

// Nebula: how tall the preview over a page's rows is: folded to a strip
// (PreviewFold), at rest, or enlarged. A tap on an open preview enlarges it,
// where it has more to show than its room at rest lets it (PreviewRoom), and
// another makes it small again; so does a fold, or another page.
internal class PreviewSize(
    private val pane: PreviewPane,
    private val durationMs: (Long) -> Long,
    // Told how it stands, whenever that may have changed.
    private val onStand: (PreviewStand) -> Unit
) {
    // The most the preview takes at rest and enlarged.
    private var rest = PreviewRoom.NO_LIMIT
    private var large = PreviewRoom.NO_LIMIT
    private val room: Int get() = if (stand.enlarged) large else rest

    var stand = PreviewStand()
        private set(value) {
            field = value
            pane.enlarged = value.enlarged
        }

    private var running: ValueAnimator? = null

    val moving: Boolean get() = running?.isRunning == true

    // The room the page's preview has.
    fun fit(rest: Int, large: Int) {
        this.rest = rest
        this.large = large
        if (!moving) pane.room = room
    }

    // Open at once, at rest.
    fun reset() {
        running?.cancel()
        stand = PreviewStand()
        settle(ViewGroup.LayoutParams.WRAP_CONTENT)
        onStand(stand)
    }

    fun foldTo(height: Int) {
        stand = stand.copy(folded = true, enlarged = false)
        onStand(stand)
        animateTo(height)
    }

    // At rest, or enlarged from there.
    fun open() {
        val height = openHeight
        stand = stand.copy(folded = false, more = if (stand.enlarged) stand.more else grows(height))
        onStand(stand)
        animateTo(height, then = ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    val openHeight: Int
        get() {
            val width = MeasureSpec.makeMeasureSpec(pane.width, MeasureSpec.EXACTLY)
            pane.measure(width, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            return pane.measuredHeight
        }

    fun resize(enlarge: Boolean) {
        if (stand.folded || moving) return
        stand = stand.copy(enlarged = enlarge)
        pane.room = room
        open()
    }

    // The preview was laid out anew: it may have more or less to show now.
    // One enlarged that has no more than its room at rest is at rest.
    fun look() {
        if (moving) return
        val fits = { stand.enlarged && !moving && pane.whole <= rest }
        if (fits()) pane.post { if (fits()) reset() }
        if (!stand.folded && !stand.enlarged) stand = stand.copy(more = grows(pane.height))
        onStand(stand)
    }

    private fun grows(tall: Int): Boolean =
        PreviewRoom.grows(tall, pane.whole, large, pane.resources.displayMetrics.density)

    private fun animateTo(height: Int, then: Int = height) {
        running?.cancel()
        val ms = durationMs(DURATION_MS)
        if (ms <= 0L || !pane.isLaidOut) {
            settle(then)
            return
        }
        pane.resizing = stand.enlarged || pane.height > rest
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
