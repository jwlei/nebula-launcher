package com.supernova.launcher.modes

import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.dp
import kotlin.math.abs

// A sideways swipe on an app's row: the row follows the finger a little way,
// ticks once it has gone far enough to count, and is let go back. Up and
// down stays the list's.
class RowSwiper(
    recycler: RecyclerView,
    // What a swipe that way does to the row; null when nothing.
    private val actionFor: (row: AppRow, toRight: Boolean) -> (() -> Unit)?,
    // Animations.factor, read as the row is let go: 0 and it is back at once.
    private val speed: () -> Float,
    // Whether it ticks: Vibrate on gestures, as an icon's own swipes ask
    // (GestureTick.onGestures).
    private val ticks: () -> Boolean
) : RecyclerView.SimpleOnItemTouchListener() {

    private val slop = ViewConfiguration.get(recycler.context).scaledTouchSlop
    private val reach = recycler.dp(REACH_DP).toFloat()
    private var row: AppRow? = null
    private var downX = 0f
    private var downY = 0f
    private var action: (() -> Unit)? = null
    private var armed = false

    override fun onInterceptTouchEvent(list: RecyclerView, e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                row = list.itemAt(e.x, e.y) as? AppRow
                downX = e.x
                downY = e.y
            }
            MotionEvent.ACTION_POINTER_DOWN -> row = null
            MotionEvent.ACTION_MOVE -> return takes(list, e)
        }
        return false
    }

    private fun takes(list: RecyclerView, e: MotionEvent): Boolean {
        val dx = e.x - downX
        val scrolls = abs(e.y - downY) > slop || list.scrollState != RecyclerView.SCROLL_STATE_IDLE
        if (scrolls) row = null
        val view = row?.takeIf { abs(dx) > slop } ?: return false
        action = actionFor(view, dx > 0)
        if (action == null) row = null
        armed = false
        // Taken from here, not from where the finger came down.
        downX = e.x
        if (action != null) list.requestDisallowInterceptTouchEvent(true)
        return action != null
    }

    override fun onTouchEvent(list: RecyclerView, e: MotionEvent) {
        val view = row ?: return
        when (e.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val travel = (e.x - downX).coerceIn(-reach * MAX_TRAVEL, reach * MAX_TRAVEL)
                view.translationX = travel * DRAG
                val far = abs(travel) >= reach
                if (far && !armed && ticks()) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                armed = far
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                view.animate().translationX(0f).setDuration((BACK_MS * speed()).toLong())
                    .setInterpolator(Motion.OUT).start()
                val run = action.takeIf { armed && e.actionMasked == MotionEvent.ACTION_UP }
                row = null
                action = null
                run?.invoke()
            }
        }
    }

    private companion object {
        const val REACH_DP = 56
        const val MAX_TRAVEL = 1.6f
        // The row lags the finger, as something held by a spring.
        const val DRAG = 0.7f
        const val BACK_MS = 180L
    }
}
