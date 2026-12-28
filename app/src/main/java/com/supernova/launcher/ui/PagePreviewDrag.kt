package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import androidx.core.view.children
import com.supernova.launcher.AppFormat
import com.supernova.launcher.data.PageNumbers
import kotlin.math.hypot

// Nebula: a page's picture held in Desktop previews and moved along the row,
// or over the grid, whose pages stand in reading order.
// The page lifts with its controls and follows the finger, the pages it
// passes make room, each page shows the number it would have there, and letting
// go moves it there in one go. Near either end
// the row, or a grid taller than its room, scrolls under it. The moved pages
// keep their places until the row is built again from the stored order (the overlay's rebuild).
class PagePreviewDrag(
    // A ScrollView for the grid, a HorizontalScrollView for the row.
    private val scroll: FrameLayout,
    // A column for each page, its picture first.
    private val row: ViewGroup,
    // A duration under the launcher's animation settings (Animations.duration).
    private val animationMs: (Long) -> Long,
    // Whether a page may be taken now; it says so itself when the layout is locked.
    private val mayLift: () -> Boolean,
    // False when the move was not made, and the pages go back.
    private val onDrop: (from: Int, to: Int) -> Boolean
) {
    private val grid = scroll is ScrollView
    private val slop = ViewConfiguration.get(row.context).scaledTouchSlop

    // The press under way on a picture. spent: it was a hold, so its lift is no tap.
    private var pressed: View? = null
    private var downX = 0f
    private var downY = 0f
    private var spent = false

    // The page in the hand, with where the pages were when it was taken.
    private var held: View? = null
    private var columns: List<View> = emptyList()
    private var places = PreviewPlaces(emptyList(), 0, 0)
    private var from = 0
    private var target = 0
    private val slot = PreviewSlot(row.context)
    private var startScrollX = 0
    private var startScrollY = 0
    private var lastX = 0f
    private var lastY = 0f
    // Past the slop since it was taken: until then nothing moves or scrolls,
    // or a page held at the screen's edge would be off without being dragged.
    private var moved = false

    val active: Boolean get() = held != null

    private val hold = Runnable { pressed?.let(::lift) }

    private val edgeScroll = object : Runnable {
        override fun run() {
            val step = if (active) edgeStep() else 0
            val before = scroll.scrollX + scroll.scrollY
            scroll.scrollBy(if (grid) 0 else step, if (grid) step else 0)
            if (scroll.scrollX + scroll.scrollY == before) return
            aim()
            row.postOnAnimation(this)
        }
    }

    init {
        val room = scroll.parent as ViewGroup
        row.background = slot
        listOf(room, scroll, row).forEach {
            // The page in the hand is drawn past the row's edges.
            it.clipChildren = false
            it.clipToPadding = false
            // A second finger anywhere on the previews goes to the picture
            // held, which it puts back; it presses nothing of its own.
            it.isMotionEventSplittingEnabled = false
        }
        // Not past a grid that scrolls: its other pages would show there too.
        row.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> room.clipChildren = row.height > scroll.height }
    }

    // No long-click listener: a screen reader would offer a hold that does
    // nothing for it. The moves in the page's menu are its way.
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
        val pages = row.children.toList()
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
        places = PreviewPlaces(pages.map { PreviewBox(it.left, it.top, it.right, it.bottom) }, from, gap)
        startScrollX = scroll.scrollX
        startScrollY = scroll.scrollY
        moved = false
        held = column
        // Its scale only: its place is the finger's (aim).
        column.animate().cancel()
        column.animate().scaleX(LIFT).scaleY(LIFT).setDuration(animationMs(LIFT_MS)).setInterpolator(Motion.OUT).start()
        column.translationZ = row.dp(LIFT_DP).toFloat()
        column.pagePicture?.held = true
        slot.show(column, places.offset(from, target))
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
        if (edgeStep() != 0) row.postOnAnimation(edgeScroll)
    }

    // The page under the finger, and the others out of the place it would take.
    private fun aim() {
        val column = held ?: return
        column.translationX = lastX - downX + scroll.scrollX - startScrollX
        column.translationY = lastY - downY + scroll.scrollY - startScrollY
        val was = target
        target = places.nearest(column.left + column.translationX, column.top + column.translationY)
        if (target == was) return
        slot.show(column, places.offset(from, target))
        columns.number(from, target)
        columns.forEachIndexed { page, other ->
            val to = places.offset(page, target)
            if (page != from && to != places.offset(page, was)) {
                slide(other, to, animationMs(SHIFT_MS))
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
        slot.hide()
        columns.number(from, to)
        columns.forEachIndexed { page, column ->
            slide(column, places.offset(page, to), animationMs(SHIFT_MS)) {
                column.translationZ = 0f
                column.pagePicture?.held = false
            }
        }
    }

    // This frame's scroll with the finger where it is: 0 away from the ends.
    private fun edgeStep(): Int {
        val at = IntArray(2).also(scroll::getLocationOnScreen)
        val start = (if (grid) at[1] else at[0]).toFloat()
        // A tall grid runs on under the bar, by its padding.
        val end = start + if (grid) scroll.height - row.paddingBottom else scroll.width
        return FolderReorderMath.edgeScrollStep(
            if (grid) lastY else lastX, start, end, scroll.dp(EDGE_DP).toFloat(), scroll.dp(EDGE_STEP_DP).toFloat()
        ).toInt()
    }

    private companion object {
        const val EDGE_DP = 48
        const val EDGE_STEP_DP = 8
        const val LIFT = 1.1f
        const val LIFT_DP = 6
        const val LIFT_MS = Motion.DRAG_LIFT_MS
        const val SHIFT_MS = Motion.REORDER_SHIFT_MS
    }
}

// A page's column where it stands, and how far one goes from there.
internal data class PreviewBox(val left: Int, val top: Int, val right: Int, val bottom: Int)
internal data class PreviewOffset(val x: Int, val y: Int)

// Where the pages stand, in page order, and how they lie with the page `from`
// taken to another place: each page between goes one place back or on. Along a
// line that is by the held page's width and the gap after it, as the row's
// columns may differ in width. To another line of the grid, whose columns
// are all alike, it is to where that place's page stood. The row is one
// line. Right to left needs nothing of its own: later pages just lie further
// left.
internal class PreviewPlaces(
    private val boxes: List<PreviewBox>,
    private val from: Int,
    private val gap: Int
) {
    // The place whose landing is nearest to the held page's top left corner.
    fun nearest(left: Float, top: Float): Int = boxes.indices.minBy {
        val landing = offset(from, it)
        hypot(boxes[from].left + landing.x - left, boxes[from].top + landing.y - top)
    }

    // How far a page lies from where it stands, with the held one at `to`.
    fun offset(page: Int, to: Int): PreviewOffset {
        val place = when (page) {
            from -> to
            in (from + 1)..to -> page - 1
            in to until from -> page + 1
            else -> page
        }
        val stands = boxes[page]
        val goes = boxes[place]
        val sameLine = goes.top < stands.bottom && stands.top < goes.bottom
        return if (sameLine) {
            PreviewOffset(along(page, place), 0)
        } else {
            PreviewOffset(goes.left - stands.left, goes.top - stands.top)
        }
    }

    private fun along(page: Int, place: Int): Int {
        val width = boxes[from].right - boxes[from].left
        val right = boxes[place].left > boxes[page].left
        return when {
            page == place -> 0
            page == from && right -> boxes[place].right - width - boxes[from].left
            page == from -> boxes[place].left - boxes[from].left
            right -> width + gap
            else -> -(width + gap)
        }
    }
}

// Every page's number with the held one at `to`.
private fun List<View>.number(from: Int, to: Int) = forEachIndexed { page, column ->
    column.pageNumber?.text = AppFormat.number(column.context, PageNumbers.afterMove(page, from, to) + 1)
}

// To its place and at its own size, at once when animations are off.
private fun slide(view: View, to: PreviewOffset, ms: Long, then: () -> Unit = {}) {
    val x = to.x.toFloat()
    val y = to.y.toFloat()
    view.animate().cancel()
    if (ms > 0L) {
        view.animate().translationX(x).translationY(y).scaleX(1f).scaleY(1f)
            .setDuration(ms).setInterpolator(Motion.MOVE).withEndAction(then).start()
        return
    }
    view.translationX = x
    view.translationY = y
    view.scaleX = 1f
    view.scaleY = 1f
    then()
}
