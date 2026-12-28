package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.widget.SeekBar
import com.supernova.launcher.R

// The minus and plus beside a bar. A tap takes one step; held, it keeps
// stepping at a steady rate once the press has outlasted the long-press
// delay, as a key repeat does, and stops at the end of the range instead of
// spinning. The value is written in settle(), which runs when the press ends,
// so a long hold saves once rather than on every step.
object Steppers {

    // Between repeated steps; the system's long-press timeout stands in for
    // the usual wait before the first of them.
    private const val REPEAT_MS = 50L

    // The beat once the range has run out: nothing left to step, so the hold
    // only waits for the finger.
    private const val IDLE_MS = 150L

    // A button's repeat rides on the button itself, as a tag, so it goes
    // when the button does. A static map held it before, and since the repeat
    // holds its button, the weak key never cleared: every stepper wired kept
    // its closed Settings screen alive (#481).
    private var View.repeat: Repeat?
        get() = getTag(R.id.tag_stepper_repeat) as? Repeat
        set(value) = setTag(R.id.tag_stepper_repeat, value)

    // step() moves the value and says whether it could: false (the end of its
    // range) stops the stepping.
    @SuppressLint("ClickableViewAccessibility") // The touch goes on to the button.
    fun hold(button: View, step: () -> Boolean, settle: () -> Unit = {}) {
        val repeat = Repeat(button, step, settle)
        button.repeat?.cancel()
        button.repeat = repeat
        button.setOnClickListener { if (step()) settle() }
        button.setOnTouchListener { _, event -> repeat.finger.touched(event.actionMasked).let { false } }
        button.setOnLongClickListener {
            // The step can move what the button is on under the finger, which
            // a list takes for a drag of its own, and the press with it.
            button.parent?.requestDisallowInterceptTouchEvent(true)
            // Taking the long press is what keeps the click from firing once
            // more when the finger lifts.
            repeat.start()
            true
        }
    }

    // The common case: the stepper moves a bar by delta, inside the bar's own
    // range, and onStep follows the value it reached.
    fun bar(button: View, bar: SeekBar, delta: Int, settle: () -> Unit = {}, onStep: () -> Unit) {
        hold(button, {
            val target = (bar.progress + delta).coerceIn(bar.min, bar.max)
            if (target == bar.progress) {
                false
            } else {
                bar.progress = target
                onStep()
                true
            }
        }, settle)
    }

    // A stepper that only taps (a settings row waiting on another one): any
    // repeat wired before is dropped.
    fun tap(button: View, onTap: () -> Unit) {
        button.repeat?.cancel()
        button.repeat = null
        button.setOnClickListener { onTap() }
        button.setOnTouchListener(null)
        button.setOnLongClickListener(null)
        button.isLongClickable = false
    }

    private class Repeat(
        private val button: View,
        private val step: () -> Boolean,
        private val settle: () -> Unit
    ) : Runnable {
        val finger = Finger()
        private var running = false

        // A held step moved the value, so the release has something to save.
        private var moved = false

        fun start() {
            running = true
            moved = false
            run()
        }

        override fun run() {
            if (!running) return
            // The press ended or a sheet closed under it.
            if (!finger.holds(button.isPressed) || !button.isAttachedToWindow) {
                val save = moved
                cancel()
                if (save) settle()
                return
            }
            val stepped = step()
            if (stepped) moved = true
            button.postDelayed(this, if (stepped) REPEAT_MS else IDLE_MS)
        }

        fun cancel() {
            running = false
            moved = false
            button.removeCallbacks(this)
        }
    }
}

// Nebula: whether a press goes on: till the finger lifts, wherever the button
// went meanwhile. Moved out from under it, the button isn't pressed any more.
// With no finger, a key's press, that is what says so.
internal class Finger {
    private var down = false

    fun touched(action: Int) {
        when (action) {
            MotionEvent.ACTION_DOWN -> down = true
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> down = false
        }
    }

    fun holds(pressed: Boolean): Boolean = down || pressed
}
