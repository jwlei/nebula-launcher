package com.jwlei.nebula.ui.settings.preview

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View

// Nebula: how much of a mark over a preview shows (MeasureMark): all of it
// while it is held, and once let go a moment more, then less until it is gone.
// The moment is by the clock, so it is as long with the system's animations
// off; the fade is as long as it is told, which is 0 with the app's off.
// onShown: how much shows now, at each change; 0 when nothing of it is left.
internal class MarkFade(private val host: View, private val onShown: (Float) -> Unit) {

    // 0 to 1.
    var shown = 0f
        private set(value) {
            field = value
            onShown(value)
            host.invalidate()
        }

    private var fadeMs = 0L
    private var fading: ValueAnimator? = null
    private val start = Runnable { fadeOut() }

    fun show() {
        halt()
        shown = 1f
    }

    fun leave(ms: Long) {
        halt()
        fadeMs = ms
        host.postDelayed(start, HOLD_MS)
    }

    fun drop() {
        halt()
        gone()
    }

    private fun halt() {
        host.removeCallbacks(start)
        // Its end is then not the fade's.
        fading.also { fading = null }?.cancel()
    }

    private fun fadeOut() {
        if (fadeMs <= 0L) return gone()
        val fade = ValueAnimator.ofFloat(1f, 0f).setDuration(fadeMs)
        fade.addUpdateListener {
            shown = it.animatedValue as Float
        }
        fade.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (fading === fade) gone()
            }
        })
        fading = fade
        fade.start()
    }

    private fun gone() {
        fading = null
        shown = 0f
    }

    companion object {
        // How long it stays once let go, before it fades: long enough to
        // look up from the slider at what it did. The menu's preview shows its
        // locked rows as long (PreviewMenuHint.locked).
        const val HOLD_MS = 1600L
    }
}
