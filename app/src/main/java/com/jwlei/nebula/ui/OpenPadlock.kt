package com.jwlei.nebula.ui

import android.animation.ValueAnimator
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import androidx.appcompat.widget.TooltipCompat
import androidx.core.view.isVisible

// Nebula: a small open padlock (view_open_padlock.xml) while a lock is off for
// a change made now: a tap puts the lock on again at once. It goes as the lock
// goes on or Nebula is left. Not for a layout unlocked for good, in Settings.
// It comes up and its shackle springs open, and it is seen to shut as it goes.
internal class OpenPadlock(
    private val view: ImageView,
    // Animations.factor; 0 and it is just there, and just gone.
    private val speed: () -> Float,
    onLock: () -> Unit
) {
    private val glyph = PadlockGlyph(view.context.dp(GLYPH_DP))
    private var shackle: ValueAnimator? = null
    private var on = false

    init {
        view.setImageDrawable(glyph)
        PressScale.attachIcon(view)
        TooltipCompat.setTooltipText(view, view.contentDescription)
        view.setOnClickListener { onLock() }
    }

    fun show(on: Boolean, topPx: Int? = null) {
        if (this.on != on) {
            this.on = on
            if (on) come() else go()
        }
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (topPx == null || params.topMargin == topPx) return
        params.topMargin = topPx
        view.layoutParams = params
    }

    private fun come() {
        if (!view.isVisible) {
            view.alpha = 0f
            glyph.open = 0f
        }
        view.isVisible = true
        swing(1f, COME_MS, OvershootInterpolator(SPRING))
        view.fade(1f, ms(Motion.SHORT_MS))
    }

    // The shackle first, or there is no telling that it shut.
    private fun go() {
        swing(0f, Motion.SHORT_MS, Motion.OUT)
        view.fade(1f, ms(SHUT_MS)) {
            if (!on) view.fade(0f, ms(Motion.SHORT_MS)) { view.isVisible = on }
        }
    }

    private fun swing(to: Float, ms: Long, curve: android.animation.TimeInterpolator) {
        shackle?.cancel()
        if (ms(ms) <= 0L) {
            glyph.open = to
            return
        }
        shackle = ValueAnimator.ofFloat(glyph.open, to).apply {
            duration = ms(ms)
            interpolator = curve
            addUpdateListener { glyph.open = it.animatedValue as Float }
            start()
        }
    }

    private fun ms(base: Long): Long = (base * speed()).toLong()

    private companion object {
        const val GLYPH_DP = 18
        const val COME_MS = 420L
        const val SHUT_MS = 260L
        const val SPRING = 2.5f
    }
}
