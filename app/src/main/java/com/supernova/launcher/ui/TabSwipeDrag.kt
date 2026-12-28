package com.supernova.launcher.ui

import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

// A sideways swipe on a list moves to the neighbouring tab the way
// the classic launcher's tab pages do (#278): the list follows the finger,
// and the lift changes tab past 40% of the width or on a fling over
// 500dp/s the way the swipe set out (SwipeTurn). Anything less springs back.
// Before, only a quick fling switched, and a deliberate drag that slowed
// before the lift did nothing at all.
//
// The neighbouring tab rides in beside the list as it moves, as the home
// pages do: the caller places it from onOffset, and a commit settles the
// list a whole width over, where that tab sits, before handing over.
//
// Watching only, so vertical scrolling is untouched, until the gesture
// reads as a sideways swipe. Then it is taken: the row under the finger
// gets a cancel and drops its press, so a swipe never opens the app it
// crosses.
//
// The list drags the drawer's sheet down with it from the top, and any
// release on the way down closes the drawer. Only a gesture steeper than 45
// degrees (PageSwipeGuard) may start that, and one that turns sideways later
// puts the sheet back (#427). Otherwise a tab swipe angled down a little, or
// one that dipped first, closed the drawer.
internal class TabSwipeDrag(
    // What moves with the finger: the list's container.
    private val list: View,
    private val host: Host
) : RecyclerView.SimpleOnItemTouchListener() {

    interface Host {
        fun swipeable(): Boolean

        // Nebula: whether the pages under the finger still turn that way
        // (+1 the next, -1 the previous): a pager's own swipe, until its end.
        fun canPage(delta: Int): Boolean = false

        // Whether there is a tab that way (+1 the next, -1 the previous).
        fun hasTab(delta: Int): Boolean

        // The list's offset as it moves, on every frame of the drag and the
        // settles; 0 once it is back in place.
        fun onOffset(offset: Float)

        // The tab that way has slid fully in: the caller shows it in the
        // list and puts the list back in place.
        fun onLanded(delta: Int)

        fun animate(): Boolean

        // True as the list starts to move, false once a drag that changed
        // nothing is back in place (a landing is the caller's).
        fun onMoving(moving: Boolean)

        // While the gesture is more sideways than down, the drawer's sheet
        // doesn't start to follow the list.
        fun holdSheet(hold: Boolean) = Unit

        // The gesture is sideways after all: a sheet it had started down
        // goes back up.
        fun putSheetBack() = Unit
    }

    private val config = ViewConfiguration.get(list.context)
    private val slop = config.scaledTouchSlop
    private val pagingSlop = config.scaledPagingTouchSlop
    private val maxVelocity = config.scaledMaximumFlingVelocity.toFloat()
    private val density = list.resources.displayMetrics.density

    private var downX = 0f
    private var downY = 0f
    private var startX = 0f
    private val setOut = SwipeSetOut(slop)
    private var totalMotion = 0f
    private var lastX = 0f
    private var dragging = false
    // Past the slop and more sideways than up or down, so far; the sheet is
    // held while it is.
    private var sideways = false
        set(value) {
            field = value
            host.holdSheet(value)
        }
    private var tracker: VelocityTracker? = null
    private val pointer = ActivePointer()

    // Nebula: from a lift that changes tab until that tab shows.
    var leaving = false
        private set

    // The list's settle after a lift. Until it lands the list sits a whole
    // width over and the neighbouring tab under the finger is only a picture
    // of it (onOffset), so a press then is held and the settle hurried
    // (DrawerController.holdTouch).
    val settle = TabSettle(::moveTo)

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pointer.down(e)
                downX = pointer.rawX(e)
                downY = pointer.rawY(e)
                setOut.down(downX)
                dragging = false
                sideways = false
                tracker?.recycle()
                tracker = VelocityTracker.obtain()
                tracker?.addOnScreen(e)
            }
            MotionEvent.ACTION_MOVE -> {
                tracker?.addOnScreen(e)
                // Before canPage: a finger the pager had first, and brought
                // back, set out that way too (SwipeTurn).
                setOut.move(pointer.rawX(e))
                val dx = abs(pointer.rawX(e) - downX)
                val dy = abs(pointer.rawY(e) - downY)
                sideways = PageSwipeGuard.isVerticalSwipe(dx, dy, slop.toFloat()) == false
                val across = dx > slop && dx > dy * SIDEWAYS_RATIO && host.swipeable()
                if (across && !host.canPage(if (pointer.rawX(e) < downX) 1 else -1)) start(rv, pointer.rawX(e))
            }
            MotionEvent.ACTION_POINTER_UP -> pointer.pointerUp(e)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // Before the list ends its scroll, which would close the
                // drawer. From the last move: a cancel can come without a
                // position.
                if (sideways) host.putSheetBack()
                sideways = false
                release()
            }
        }
        return dragging
    }

    // A view in the list has taken the rest of the gesture; its lift won't
    // come here.
    override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        if (disallowIntercept) sideways = false
    }

    override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
        if (!dragging) return
        tracker?.addOnScreen(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_MOVE -> follow(pointer.rawX(e))
            MotionEvent.ACTION_POINTER_UP -> pointer.pointerUp(e)
            MotionEvent.ACTION_UP -> finish(pointer.rawX(e), cancelled = false)
            MotionEvent.ACTION_CANCEL -> finish(pointer.rawX(e), cancelled = true)
        }
    }

    private fun start(rv: RecyclerView, x: Float) {
        dragging = true
        // Taking the gesture ends the list's scroll, which would close the
        // drawer.
        host.putSheetBack()
        sideways = false
        // From where the swipe was claimed, so the list doesn't jump by the
        // slop.
        startX = x
        lastX = x
        totalMotion = 0f
        // A settle still running finishes at once: a landing lands, a
        // spring back is back in place.
        settle.end()
        list.animate().cancel()
        host.onMoving(true)
        rv.parent?.requestDisallowInterceptTouchEvent(true)
    }

    private fun follow(x: Float) {
        totalMotion += abs(x - lastX)
        lastX = x
        val dx = x - startX
        // Past the first or last tab (Loop tabs off) the list gives a little
        // and comes back, like the edge of a page.
        val delta = if (dx < 0) 1 else -1
        moveTo(if (dx != 0f && !host.hasTab(delta)) dx * EDGE_RESISTANCE else dx)
    }

    private fun moveTo(offset: Float) {
        list.translationX = offset
        host.onOffset(offset)
    }

    private fun finish(x: Float, cancelled: Boolean) {
        val velocityTracker = tracker
        velocityTracker?.computeCurrentVelocity(MS_PER_S, maxVelocity)
        val velocity = velocityTracker?.getXVelocity(pointer.id) ?: 0f
        release()
        val width = list.width.toFloat()
        // Measured from the press, as the pager does; the list itself only
        // moved from where the swipe was claimed.
        val dx = x - downX
        val delta = if (cancelled || width <= 0f) 0 else target(dx, velocity, width)
        if (delta != 0 && host.hasTab(delta)) {
            // On a whole width over, where the next tab sits.
            leaving = true
            settleTo(-delta * width, abs(velocity)) {
                host.onLanded(delta)
                list.post { leaving = false }
            }
        } else {
            // Back in place.
            settleTo(0f, abs(velocity)) { host.onMoving(false) }
        }
    }

    // The classic launcher pager's choice on a lift, but for a fling back
    // towards where the swipe began, which stays there however short the
    // move (SwipeTurn).
    private fun target(dx: Float, velocity: Float, width: Float): Int {
        val fling = totalMotion > pagingSlop && abs(velocity) > FLING_THRESHOLD_DP * density
        // The next tab comes in as the finger goes left.
        return -SwipeTurn.side(dx, if (fling) velocity else 0f, setOut.way, width * SIGNIFICANT_MOVE)
    }

    // In the pager's settle time for the finger's speed.
    private fun settleTo(target: Float, velocityPxPerS: Float, done: () -> Unit) {
        val from = list.translationX
        if (!host.animate() || from == target) {
            moveTo(target)
            done()
            return
        }
        val ms = PageFlingSettle.durationMs(abs(target - from).toInt(), list.width, velocityPxPerS, density)
        settle.start(from, target, ms.toLong(), PageFlingSettle.QuinticOut, done)
    }

    private fun release() {
        dragging = false
        tracker?.recycle()
        tracker = null
    }

    private companion object {
        const val SIDEWAYS_RATIO = 1.5f
        // The classic launcher pager's thresholds.
        const val SIGNIFICANT_MOVE = 0.4f
        const val FLING_THRESHOLD_DP = 500f
        const val EDGE_RESISTANCE = 0.25f
        const val MS_PER_S = 1000
    }
}

// Nebula: the finger a swipe follows, as Android's own drag helpers keep it:
// the first one down, and when that one lifts, one still down, read from where
// the first was. Else a second finger makes the list jump or switch tabs.
private class ActivePointer {
    var id = MotionEvent.INVALID_POINTER_ID
        private set
    private var shiftX = 0f
    private var shiftY = 0f

    fun down(e: MotionEvent) {
        id = e.getPointerId(0)
        shiftX = 0f
        shiftY = 0f
    }

    fun pointerUp(e: MotionEvent) {
        if (e.getPointerId(e.actionIndex) != id || e.pointerCount < 2) return
        val fromX = rawX(e)
        val fromY = rawY(e)
        id = e.getPointerId(if (e.actionIndex == 0) 1 else 0)
        shiftX += rawX(e) - fromX
        shiftY += rawY(e) - fromY
    }

    // On the screen: getRawX(index) is API 29, but every finger is off its
    // view by as much as the first one is.
    fun rawX(e: MotionEvent): Float = e.rawX - e.x + e.getX(index(e)) - shiftX

    fun rawY(e: MotionEvent): Float = e.rawY - e.y + e.getY(index(e)) - shiftY

    private fun index(e: MotionEvent): Int = e.findPointerIndex(id).coerceAtLeast(0)
}

// Screen coordinates throughout: the list's own move with the list, which
// follows the finger, so they saw only part of each drag and its speed.
internal fun VelocityTracker.addOnScreen(e: MotionEvent) {
    val onScreen = MotionEvent.obtain(e)
    onScreen.setLocation(e.rawX, e.rawY)
    addMovement(onScreen)
    onScreen.recycle()
}
