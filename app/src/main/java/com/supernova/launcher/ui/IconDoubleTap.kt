package com.supernova.launcher.ui

import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.hypot

// Nebula: an icon with a double tap bound. Its tap can't run on the lift any
// more, since a second tap may follow: the lift is taken here, and the tap
// (the icon's click: open the app, the folder) runs once the double-tap
// timeout has passed with no second one. A second tap within it runs
// `onDoubleTap` instead. A press held into a long-press, or one that moved,
// is not a tap and is left to the icon (its menu, its drag).
class IconDoubleTap(private val view: View, private val onDoubleTap: () -> Unit) {
    private val slop = ViewConfiguration.get(view.context).scaledTouchSlop
    private val timeoutMs = ViewConfiguration.getDoubleTapTimeout().toLong()
    private var downX = 0f
    private var downY = 0f
    // The first tap's lift, while its tap waits; NONE when none waits.
    private var firstUpAt = NONE
    private val singleTap = Runnable {
        firstUpAt = NONE
        waiting.remove(this)
        view.performClick()
    }

    // True when it took the event: the lift of a tap.
    fun onTouch(v: View, event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            downX = event.rawX
            downY = event.rawY
            // A second press in time: the first tap's wait ends here, so a
            // press held into the menu or a drag never opens the app mid-way.
            // Its lift, if a tap, is the double tap.
            if (firstUpAt != NONE && isSecondTap(firstUpAt, event.downTime, timeoutMs)) view.removeCallbacks(singleTap)
        }
        val tap = event.actionMasked == MotionEvent.ACTION_UP &&
            event.eventTime - event.downTime < ViewConfiguration.getLongPressTimeout() &&
            hypot(event.rawX - downX, event.rawY - downY) <= slop
        if (tap) {
            cancelPress(v, event)
            onTap(event)
        }
        return tap
    }

    private fun onTap(event: MotionEvent) {
        val second = firstUpAt != NONE && isSecondTap(firstUpAt, event.downTime, timeoutMs)
        view.removeCallbacks(singleTap)
        if (second) {
            firstUpAt = NONE
            waiting.remove(this)
            onDoubleTap()
        } else {
            firstUpAt = event.eventTime
            waiting.add(this)
            view.postDelayed(singleTap, timeoutMs)
        }
    }

    // The lift is taken from the icon's own handler, so its press state and
    // pending long-press are cleared by hand.
    private fun cancelPress(v: View, event: MotionEvent) {
        val cancel = MotionEvent.obtain(event)
        cancel.action = MotionEvent.ACTION_CANCEL
        v.onTouchEvent(cancel)
        cancel.recycle()
    }

    companion object {
        private const val NONE = -1L

        // The icons whose tap waits, so a Home press or the launcher going
        // away calls them off: the app opened over the home screen after
        // the press. Touched on the main thread only.
        private val waiting = LinkedHashSet<IconDoubleTap>()

        fun cancelPending() {
            waiting.forEach {
                it.view.removeCallbacks(it.singleTap)
                it.firstUpAt = NONE
            }
            waiting.clear()
        }

        // Whether a press at `downAt` is the second of a double tap whose
        // first lifted at `firstUpAt` (both uptime millis).
        fun isSecondTap(firstUpAt: Long, downAt: Long, timeoutMs: Long): Boolean =
            downAt - firstUpAt in 0..timeoutMs
    }
}
