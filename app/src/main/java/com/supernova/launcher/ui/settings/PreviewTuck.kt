package com.supernova.launcher.ui.settings

import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import androidx.core.animation.doOnEnd
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView

// Nebula: the pinned preview folds away after a scroll down and comes
// back at the page's top, when a bar is moved (U3), or from the toolbar's
// preview button (onChanged shows it). A scroll up on the way leaves it
// folded: a small one brought it back over the rows being read. The preview
// takes about a third of a phone's height, which left a long page little
// room for its rows.
class PreviewTuck(
    private val frame: View,
    list: RecyclerView,
    // The launcher's animation speed: 0 for none.
    private val speed: () -> Float
) {
    var tucked = false
        private set(value) {
            if (field == value) return
            field = value
            onChanged?.invoke()
        }

    // Folded away or back out.
    var onChanged: (() -> Unit)? = null

    private var animator: ValueAnimator? = null

    // Nebula: pinned, the preview stays out however the list scrolls.
    var pinned = false
        set(value) {
            field = value
            if (value) tuck(false)
        }

    // How far the list moved in the gesture under way, down positive.
    private var travel = 0

    init {
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                when (newState) {
                    RecyclerView.SCROLL_STATE_DRAGGING -> travel = 0
                    // Decided once the finger is off: folding the preview
                    // moves the list under a finger still on it, which the
                    // list takes for a scroll back, and the two fought.
                    else -> decide(rv)
                }
            }

            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                travel += dy
            }
        })
    }

    private fun decide(rv: RecyclerView) {
        if (!frame.isVisible || pinned) {
            travel = 0
            return
        }
        val slop = SLOP_DP * frame.resources.displayMetrics.density
        when {
            !rv.canScrollVertically(-1) -> tuck(false)
            travel > slop -> tuck(true)
        }
        travel = 0
    }

    fun show() = tuck(false)

    // A new page starts with its preview out, at its own height.
    fun reset() {
        animator?.cancel()
        tucked = false
        setHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    // Folded at once: a page returned to as it was left (PagePlaces).
    fun fold() {
        if (pinned || !frame.isVisible) return
        animator?.cancel()
        tucked = true
        setHeight(0)
    }

    private fun tuck(hide: Boolean) {
        if (hide == tucked || !frame.isVisible) return
        tucked = hide
        animator?.cancel()
        val from = frame.height
        val to = if (hide) 0 else naturalHeight()
        val duration = (DURATION_MS * speed()).toLong()
        if (duration <= 0L || from == to) {
            setHeight(if (hide) 0 else ViewGroup.LayoutParams.WRAP_CONTENT)
            return
        }
        animator = ValueAnimator.ofInt(from, to).apply {
            this.duration = duration
            addUpdateListener { setHeight(it.animatedValue as Int) }
            doOnEnd { if (!tucked) setHeight(ViewGroup.LayoutParams.WRAP_CONTENT) }
            start()
        }
    }

    private fun naturalHeight(): Int {
        frame.measure(
            View.MeasureSpec.makeMeasureSpec(frame.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        return frame.measuredHeight
    }

    private fun setHeight(height: Int) {
        val params = frame.layoutParams
        if (params.height == height) return
        params.height = height
        frame.layoutParams = params
    }

    private companion object {
        const val SLOP_DP = 24
        const val DURATION_MS = 220f
    }
}
