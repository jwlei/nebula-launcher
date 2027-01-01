package com.jwlei.nebula.ui

import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.OvershootInterpolator
import com.jwlei.nebula.ui.PadlockFace.Part
import kotlin.math.PI
import kotlin.math.sin

// Nebula: how a PadlockButton moves: pushed in, filled for as long as it is
// held, run back and shaken when let go early, and sprung open.
internal class PadlockMotion(private val view: View, private val face: PadlockFace) {

    // Animations.factor: at 0 only its shade answers the press.
    var speed: () -> Float = { 1f }

    private val running = mutableMapOf<Part, Animator>()
    private var shaking: Animator? = null

    fun press() {
        play(Part.PUSH, 1f, IN_MS)
        // In the hold's own time, not the animations'.
        if (speed() > 0f) run(Part.FILL, 1f, HomeDropMark.holdMs, null)
    }

    fun back() {
        play(Part.PUSH, 0f, OUT_MS)
        play(Part.FILL, 0f, OUT_MS)
    }

    fun shake() {
        if (speed() <= 0f) return
        shaking?.cancel()
        val by = view.context.dp(SHAKE_DP).toFloat()
        shaking = ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0f, by).apply {
            duration = (SHAKE_MS * speed()).toLong()
            // To one side and the other, each time less, and back in place.
            setInterpolator { (1f - it) * sin(it * SWAYS * PI.toFloat()) }
            start()
        }
    }

    // How long it takes.
    fun open(): Long {
        running.remove(Part.FILL)?.cancel()
        face[Part.FILL] = 1f
        val spring = OvershootInterpolator(SPRING)
        play(Part.PUSH, 0f, OPEN_MS, spring)
        play(Part.SHACKLE, 1f, OPEN_MS, spring)
        play(Part.GLOW, 1f, OPEN_MS)
        return (OPEN_MS * speed()).toLong()
    }

    fun stop() {
        running.values.toList().forEach(Animator::cancel)
        running.clear()
        shaking?.cancel()
        view.translationX = 0f
    }

    private fun play(part: Part, to: Float, ms: Long, curve: TimeInterpolator = Motion.OUT) =
        run(part, to, (ms * speed()).toLong(), curve)

    // One of each kind at a time: a new one takes over where the last is.
    private fun run(part: Part, to: Float, ms: Long, curve: TimeInterpolator?) {
        running.remove(part)?.cancel()
        if (ms <= 0L) {
            face[part] = to
            return view.invalidate()
        }
        running[part] = ValueAnimator.ofFloat(face[part], to).apply {
            duration = ms
            interpolator = curve
            addUpdateListener {
                face[part] = it.animatedValue as Float
                view.invalidate()
            }
            start()
        }
    }

    private companion object {
        const val IN_MS = 120L
        const val OUT_MS = 240L
        const val OPEN_MS = 340L
        const val SHAKE_MS = 340L
        const val SHAKE_DP = 5
        const val SWAYS = 5f
        const val SPRING = 2.2f
    }
}
