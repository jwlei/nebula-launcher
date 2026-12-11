package com.supernova.launcher.ui.settings

import android.animation.ValueAnimator
import android.view.View
import android.view.ViewGroup
import androidx.core.animation.doOnEnd
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView

// Nebula: the pinned preview folds away while the page scrolls down and
// comes back on a scroll up, at the top, or when a bar is moved (U3). The
// preview takes about a third of a phone's height, which left a long page
// little room for its rows.
class PreviewTuck(
    private val frame: View,
    list: RecyclerView,
    // The launcher's animation speed: 0 for none.
    private val speed: () -> Float
) {
    private var tucked = false
    private var animator: ValueAnimator? = null

    init {
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (!frame.isVisible) return
                when {
                    !rv.canScrollVertically(-1) -> tuck(false)
                    dy > SCROLL_SLOP -> tuck(true)
                    dy < -SCROLL_SLOP -> tuck(false)
                }
            }
        })
    }

    fun show() = tuck(false)

    // A new page starts with its preview out, at its own height.
    fun reset() {
        animator?.cancel()
        tucked = false
        setHeight(ViewGroup.LayoutParams.WRAP_CONTENT)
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
        const val SCROLL_SLOP = 6
        const val DURATION_MS = 220f
    }
}
