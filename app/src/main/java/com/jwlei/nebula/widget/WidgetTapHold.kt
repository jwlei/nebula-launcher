package com.jwlei.nebula.widget

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.jwlei.nebula.ui.HoldDelay
import com.jwlei.nebula.ui.IconDoubleTap
import kotlin.math.hypot

// Nebula: a tap on an empty spot of a widget that takes it (EmptySpot), while
// a double tap of the home screen's is bound: held back until a second can no
// longer follow, as an icon's is (IconDoubleTap), then given to the widget. A
// second tap in time is the home screen's, whose detector sees both, and the
// widget gets neither. A press that moves or is held is the widget's at once.
class WidgetTapHold(
    private val view: View,
    private val forward: (MotionEvent) -> Boolean,
    private val holds: (x: Int, y: Int) -> Boolean
) {
    private val slop = ViewConfiguration.get(view.context).scaledTouchSlop
    private val timeoutMs = ViewConfiguration.getDoubleTapTimeout().toLong()
    private var held = false
    private var second = false
    private var downX = 0f
    private var downY = 0f
    private var tapX = 0f
    private var tapY = 0f
    private var firstUpAt = NONE
    private val single = Runnable(::giveTap)

    fun onTouch(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) onDown(event)
        val lift = event.actionMasked == MotionEvent.ACTION_UP
        // A second press that swiped is a double tap and a swipe: not a tap either.
        val taken = held && lift && (second || isTap(event))
        if (taken) onTap(event)
        return if (taken) true else forward(event)
    }

    private fun onDown(event: MotionEvent) {
        downX = event.rawX
        downY = event.rawY
        held = holds(event.rawX.toInt(), event.rawY.toInt())
        val inTime = firstUpAt != NONE && IconDoubleTap.isSecondTap(firstUpAt, event.downTime, timeoutMs)
        second = held && inTime
        view.removeCallbacks(single)
        // Pressed elsewhere meanwhile, on a part with a tap of its own: the
        // first tap was a tap, and comes before this one.
        if (inTime && !held) giveTap() else forget()
    }

    private fun isTap(event: MotionEvent): Boolean =
        event.eventTime - event.downTime < HoldDelay.menuMs &&
            hypot(event.rawX - downX, event.rawY - downY) <= slop

    private fun onTap(event: MotionEvent) {
        send(MotionEvent.ACTION_CANCEL, event.downTime, event.x, event.y)
        if (second) return
        firstUpAt = event.eventTime
        tapX = event.x
        tapY = event.y
        waiting.add(this)
        view.postDelayed(single, timeoutMs)
    }

    // The tap as the finger made it, for whichever part of the widget it is on.
    private fun giveTap() {
        forget()
        val now = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, now, tapX, tapY)
        send(MotionEvent.ACTION_UP, now, tapX, tapY)
    }

    private fun send(action: Int, downTime: Long, x: Float, y: Float) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        forward(event)
        event.recycle()
    }

    private fun forget() {
        view.removeCallbacks(single)
        firstUpAt = NONE
        waiting.remove(this)
    }

    companion object {
        private const val NONE = -1L

        // Those whose tap waits, called off with the icons' (IconDoubleTap).
        private val waiting = LinkedHashSet<WidgetTapHold>()

        fun cancelPending() = waiting.toList().forEach { it.forget() }
    }
}
