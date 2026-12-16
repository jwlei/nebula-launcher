package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.View
import com.supernova.launcher.data.IconGesture
import android.view.animation.DecelerateInterpolator
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// What an icon does when its swipe fires (#455), as the reference
// launcher plays it: the whole icon, label and shadow with it, moves 8dp the
// way the finger went, the action runs as it gets there, and the icon
// settles back. It doesn't follow the finger; the nudge is the feedback.
object IconSwipeNudge {
    const val OFFSET_DP = 8f
    const val OUT_MS = 125L
    const val BACK_MS = 100L

    // The nudge along x and y: up is toward the top of the screen, left
    // toward its start. A double tap has none.
    fun offsetPx(density: Float, gesture: IconGesture): Pair<Float, Float> {
        val step = OFFSET_DP * density
        return when (gesture) {
            IconGesture.UP -> 0f to -step
            IconGesture.DOWN -> 0f to step
            IconGesture.LEFT -> -step to 0f
            IconGesture.RIGHT -> step to 0f
            IconGesture.DOUBLE_TAP -> 0f to 0f
        }
    }

    // Plays the nudge on `view` and runs `then` once, as the out leg ends,
    // or with `atRest` once the icon is back: a folder opening from the icon
    // places itself by where the icon is on screen. With the launcher's
    // animations off, or the view gone from the window, `then` runs at once.
    fun play(view: View, gesture: IconGesture, prefs: LauncherPrefs, atRest: Boolean = false, then: () -> Unit) {
        // A swipe still nudging from the last flick finishes first.
        (view.getTag(R.id.tag_swipe_nudge) as? Animator)?.end()
        if (!Animations.enabled(prefs) || !view.isAttachedToWindow || gesture == IconGesture.DOUBLE_TAP) {
            then()
            return
        }
        var ran = false
        val runOnce = {
            if (!ran) {
                ran = true
                then()
            }
        }
        val (dx, dy) = offsetPx(view.resources.displayMetrics.density, gesture)
        val sideways = gesture.sideways
        val axis = if (sideways) View.TRANSLATION_X else View.TRANSLATION_Y
        val offset = if (sideways) dx else dy
        val out = ObjectAnimator.ofFloat(view, axis, axis.get(view), offset)
            .setDuration(Animations.duration(prefs, OUT_MS))
        out.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (!atRest) runOnce()
            }
        })
        val back = ObjectAnimator.ofFloat(view, axis, offset, 0f)
            .setDuration(Animations.duration(prefs, BACK_MS))
        val set = AnimatorSet()
        set.play(out).before(back)
        set.interpolator = DecelerateInterpolator()
        set.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                axis.set(view, 0f)
                if (view.getTag(R.id.tag_swipe_nudge) === set) view.setTag(R.id.tag_swipe_nudge, null)
                runOnce()
            }
        })
        view.setTag(R.id.tag_swipe_nudge, set)
        set.start()
    }
}
