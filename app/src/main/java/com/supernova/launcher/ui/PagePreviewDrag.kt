package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import androidx.core.view.children
import kotlin.math.abs
import kotlin.math.hypot

// Nebula: a page's picture held in Desktop previews and moved along the row.
// The page lifts with its controls and follows the finger, the pages it
// passes make room, and letting go moves it there in one go. Near either end
// of the screen the row scrolls under it. The moved pages keep their places
// until the row is built again from the stored order (the overlay's rebuild).
class PagePreviewDrag(
    private val scroll: HorizontalScrollView,
    // A column for each page, then the "+".
    private val row: ViewGroup,
    // A duration under the launcher's animation settings (Animations.duration).
    private val animationMs: (Long) -> Long,
    // Whether a page may be taken now; it says so itself when the layout is locked.
    private val mayLift: () -> Boolean,
    // False when the move was not made, and the pages go back.
    private val onDrop: (from: Int, to: Int) -> Boolean
) {
    private val slop = ViewConfiguration.get(row.context).scaledTouchSlop

    // The press under way on a picture. spent: it was a hold, so its lift is no tap.
    private var pressed: View? = null
    private var downX = 0f
    private var downY = 0f
    private var spent = false

    // The page in the hand, with where the pages were when it was taken.
    private var held: View? = null
    private var columns: List<View> = emptyList()
    private var places = PreviewPlaces(emptyList(), emptyList(), 0, 0)
    private var from = 0
    private var target = 0
    private var startScrollX = 0
    private var lastX = 0f
    private var lastY = 0f
    // Past the slop since it was taken: until then nothing moves or scrolls,
    // or a page held at the screen's edge would be off without being dragged.
    private var moved = false

    val active: Boolean get() = held != null

    private val hold = Runnable { pressed?.let(::lift) }

    private val edgeScroll = object : Runnable {
        override fun run() {
            val step = if (active) edgeStep(scroll, lastX) else 0
            val before = scroll.scrollX
            scroll.scrollBy(step, 0)
            if (scroll.scrollX == before) return
            aim()
            row.postOnAnimation(this)
        }
    }

    init {
        listOf(scroll.parent as ViewGroup, scroll, row).forEach {
            // The page in the hand is drawn past the row's edges.
            it.clipChildren = false
            // A second finger anywhere on the previews goes to the picture
            // held, which it puts back; it presses nothing of its own.
            it.isMotionEventSplittingEnabled = false
        }
        row.clipToPadding = false
    }

    // No long-click listener: a screen reader would offer a hold that does
    // nothing for it. The arrows are its way.
    @SuppressLint("ClickableViewAccessibility")
    fun watch(thumb: View) = thumb.setOnTouchListener { view, ev -> onTouch(view, ev) }

    // Everything back where it was: a second finger, a gesture the system
    // took, the previews closing or being built again.
    fun cancel() {
        stop()
        if (!active) return
        held = null
        settle(from)
    }

    // True once the press is a hold: the picture's own tap sees none of it.
    private fun onTouch(thumb: View, ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancel()
                spent = false
                pressed = thumb
                downX = ev.rawX
                downY = ev.rawY
                row.postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> follow(ev.rawX, ev.rawY)
            MotionEvent.ACTION_UP -> drop()
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> cancel()
        }
        return spent
    }

    private fun lift(thumb: View) {
        val pages = row.children.toList().dropLast(1)
        // A page alone has nowhere to go.
        if (pages.size < 2) return
        spent = true
        PressScale.release(thumb)
        val column = thumb.parent as View
        if (column !in pages || !mayLift()) return
        // The row would scroll on the move to come.
        row.requestDisallowInterceptTouchEvent(true)
        columns = pages
        from = pages.indexOf(column)
        target = from
        val gap = (column.layoutParams as ViewGroup.MarginLayoutParams).marginEnd
        places = PreviewPlaces(pages.map { it.left }, pages.map { it.right }, from, gap)
        startScrollX = scroll.scrollX
        moved = false
        held = column
        // Its scale only: its place is the finger's (aim).
        column.animate().cancel()
        column.animate().scaleX(LIFT).scaleY(LIFT).setDuration(animationMs(LIFT_MS)).setInterpolator(Motion.OUT).start()
        column.translationZ = row.dp(LIFT_DP).toFloat()
        column.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun follow(rawX: Float, rawY: Float) {
        lastX = rawX
        lastY = rawY
        val far = hypot(rawX - downX, rawY - downY) > slop
        if (!active) {
            // The start of a scroll, not a hold.
            if (far) row.removeCallbacks(hold)
            return
        }
        moved = moved || far
        if (!moved) return
        aim()
        row.removeCallbacks(edgeScroll)
        if (edgeStep(scroll, rawX) != 0) row.postOnAnimation(edgeScroll)
    }

    // The page under the finger, and the others out of the place it would take.
    private fun aim() {
        val column = held ?: return
        column.translationX = lastX - downX + scroll.scrollX - startScrollX
        column.translationY = lastY - downY
        val was = target
        target = places.nearest(column.left + column.translationX)
        if (target == was) return
        columns.forEachIndexed { page, other ->
            val to = places.offset(page, target)
            if (page != from && to != places.offset(page, was)) {
                slide(other, to.toFloat(), animationMs(SHIFT_MS))
            }
        }
    }

    private fun drop() {
        stop()
        if (!active) return
        held = null
        val made = target != from && onDrop(from, target)
        Haptics.drop(row, landed = made || target == from)
        settle(if (made) target else from)
    }

    private fun stop() {
        pressed = null
        row.removeCallbacks(hold)
        row.removeCallbacks(edgeScroll)
    }

    // Every page to its place with the held one at `to`.
    private fun settle(to: Int) {
        columns.forEachIndexed { page, column ->
            slide(column, places.offset(page, to).toFloat(), animationMs(SHIFT_MS)) { column.translationZ = 0f }
        }
    }

    private companion object {
        const val LIFT = 1.05f
        const val LIFT_DP = 6
        const val LIFT_MS = Motion.DRAG_LIFT_MS
        const val SHIFT_MS = Motion.REORDER_SHIFT_MS
    }
}

// Where the pages of the row stand and how they lie with the page `from`
// taken to another place: the pages between close up by its width and the gap
// after it. lefts and rights are the columns' edges in page order; the
// columns differ in width with the controls they have. A right-to-left row
// needs nothing of its own: its later pages just lie further left.
internal class PreviewPlaces(
    private val lefts: List<Int>,
    private val rights: List<Int>,
    private val from: Int,
    private val gap: Int
) {
    // The place whose landing is nearest to the held page's left edge.
    fun nearest(left: Float): Int = lefts.indices.minBy { abs(lefts[from] + offset(from, it) - left) }

    // How far a page lies from where it stands, with the held one at `to`.
    fun offset(page: Int, to: Int): Int {
        val width = rights[from] - lefts[from]
        val passed = page in (from + 1)..to || page in to until from
        return when {
            page == from && lefts[to] > lefts[from] -> rights[to] - width - lefts[from]
            page == from -> lefts[to] - lefts[from]
            !passed -> 0
            lefts[page] > lefts[from] -> -(width + gap)
            else -> width + gap
        }
    }
}

// This frame's scroll of the row with the finger at rawX: 0 away from the ends.
private fun edgeStep(scroll: View, rawX: Float): Int {
    val left = IntArray(2).also(scroll::getLocationOnScreen)[0].toFloat()
    return FolderReorderMath.edgeScrollStep(
        rawX, left, left + scroll.width, scroll.dp(EDGE_DP).toFloat(), scroll.dp(EDGE_STEP_DP).toFloat()
    ).toInt()
}

// Along the row to x, level with it and at its own size, at once when
// animations are off.
private fun slide(view: View, x: Float, ms: Long, then: () -> Unit = {}) {
    view.animate().cancel()
    if (ms > 0L) {
        view.animate().translationX(x).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(ms).setInterpolator(Motion.MOVE).withEndAction(then).start()
        return
    }
    view.translationX = x
    view.translationY = 0f
    view.scaleX = 1f
    view.scaleY = 1f
    then()
}

private const val EDGE_DP = 48
private const val EDGE_STEP_DP = 8
