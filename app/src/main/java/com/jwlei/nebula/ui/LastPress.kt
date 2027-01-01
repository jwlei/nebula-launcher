package com.jwlei.nebula.ui

import android.graphics.Point
import android.os.SystemClock
import android.view.MotionEvent

// Nebula: where on the screen a finger last went down, in the home screen's
// window, a folder's or a menu's, for what comes up under it (LockPad).
internal class LastPress {
    private var x = 0
    private var y = 0
    private var held = false
    private var endedAt = 0L

    fun note(ev: MotionEvent) = note(ev.actionMasked, ev.rawX.toInt(), ev.rawY.toInt(), ev.eventTime)

    internal fun note(action: Int, rawX: Int, rawY: Int, at: Long) {
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                x = rawX
                y = rawY
                held = true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> held = false
        }
        endedAt = at
    }

    // Null once the finger has been gone a while: what is asked for then came
    // from a screen reader or a keyboard.
    fun point(): Point? = at(SystemClock.uptimeMillis())?.let { (x, y) -> Point(x, y) }

    internal fun at(now: Long): Pair<Int, Int>? = (x to y).takeIf { held || (endedAt > 0 && now - endedAt < GONE_MS) }

    private companion object {
        const val GONE_MS = 1_000L
    }
}
