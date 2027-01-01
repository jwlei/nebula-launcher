package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.google.android.material.tabs.TabLayout
import kotlin.math.abs

// All or a group tab held and then moved along the drawer's tab bar: its menu
// goes, the tab follows the finger, the tabs it passes step aside, and the
// lift stores the new order. Work and Private keep their places at the end; All
// and the group tabs stand together before them and move among each other only
// (TabReorderMath.idOf). Near either end of a bar wider than the screen, the
// bar scrolls under the held tab.
//
// The bar is rebuilt from the stored order (the tab views are pooled and
// reused), so the moved views keep their offsets until then: reset() clears
// them as the rebuild starts, and a lift that changed nothing clears them at
// once.
//
// Nebula: in a bar of several rows (DrawerTabs) the tab goes up and down too,
// and the others move to where they will be with it let go there (TabRows).
class TabReorder(
    private val tabs: DrawerTabs,
    // The bar's indicator colour, put back when a drag ends.
    private val indicatorColor: () -> Int,
    // A duration under the launcher's animation settings (Animations.duration).
    private val animationMs: (Long) -> Long,
    // Nebula: Lock drawer is on: a tab pulled away stays, and onRefused hears
    // which, by its name.
    private val locked: () -> Boolean = { false },
    private val onRefused: (View, CharSequence?) -> Unit = { _, _ -> },
    // The group tabs' ids in their new order, All's (AllTab.ID) among them
    // unless it is hidden.
    private val onMoved: (List<String>) -> Unit
) {
    private val slop = ViewConfiguration.get(tabs.context).scaledTouchSlop
    private val pull = tabs.context.dp(LiveDragController.LOCKED_PULL_DP)

    // The press under way on a tab view.
    private var downRawX = 0f
    private var downRawY = 0f
    private var armedView: View? = null
    private var closeMenu: (() -> Unit)? = null

    // The drag, once the held tab has moved.
    private var dragging: View? = null
    private var movableViews: List<View> = emptyList()
    private var ids: List<String> = emptyList()
    private var from = 0
    private var target = 0
    private var startScrollX = 0
    private var indicatorHidden = false
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var edgeStep = 0
    private val edgeScroll = object : Runnable {
        override fun run() {
            if (dragging == null || edgeStep == 0) return
            val before = tabs.scrollX
            tabs.scrollBy(edgeStep, 0)
            if (tabs.scrollX != before) follow(lastRawX, lastRawY)
            tabs.postOnAnimation(this)
        }
    }

    // Every tab view of the bar, after each rebuild: the press is watched on
    // all of them (pooled views change tabs), and acted on only once arm()
    // says the press became the menu of a tab that can be moved.
    @SuppressLint("ClickableViewAccessibility")
    fun watch(view: View) {
        view.setOnTouchListener { v, ev -> onTouch(v, ev) }
    }

    // The tab's long-press opened its menu: a move from here is a drag. Only
    // a tab that can be moved, among two or more, has anywhere to go.
    fun arm(view: View, closeMenu: () -> Unit) {
        val movable = movableTabs()
        if (movable.size < 2 || movable.none { it.view === view }) return
        armedView = view
        this.closeMenu = closeMenu
        // The bar would scroll, and the drawer close, on the move to come.
        view.parent?.requestDisallowInterceptTouchEvent(true)
    }

    // The rebuild is under way: the views go back to where they lay out.
    fun reset() {
        tabs.removeCallbacks(edgeScroll)
        edgeStep = 0
        for (i in 0 until tabs.tabCount) {
            tabs.getTabAt(i)?.view?.apply {
                animate().cancel()
                translationX = 0f
                translationY = 0f
                translationZ = 0f
            }
        }
        if (indicatorHidden) tabs.setSelectedTabIndicatorColor(indicatorColor())
        indicatorHidden = false
        dragging = null
    }

    private fun movableTabs(): List<TabLayout.Tab> =
        (0 until tabs.tabCount).mapNotNull { tabs.getTabAt(it) }.filter { TabReorderMath.idOf(it.tag) != null }

    // True once the press is a drag: the tab's own click and long-press
    // see none of it.
    private fun onTouch(view: View, ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = ev.rawX
                downRawY = ev.rawY
                armedView = null
                closeMenu = null
            }
            MotionEvent.ACTION_MOVE -> {
                val down = if (tabs.rows == null) 0f else abs(ev.rawY - downRawY)
                val travel = maxOf(abs(ev.rawX - downRawX), down)
                if (dragging == null && armedView === view && travel > slop) {
                    if (!locked() || travel > pull) start(view)
                }
                if (dragging === view) move(ev.rawX, ev.rawY)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                armedView = null
                closeMenu = null
                if (dragging === view) {
                    drop(cancelled = ev.actionMasked == MotionEvent.ACTION_CANCEL)
                    return true
                }
            }
        }
        return dragging === view
    }

    private fun move(rawX: Float, rawY: Float) {
        lastRawX = rawX
        lastRawY = rawY
        follow(rawX, rawY)
        edgeStep = edgeStepAt(rawX)
        tabs.removeCallbacks(edgeScroll)
        if (edgeStep != 0) tabs.postOnAnimation(edgeScroll)
    }

    private fun start(view: View) {
        closeMenu?.invoke()
        closeMenu = null
        val movable = movableTabs()
        if (locked()) {
            armedView = null
            return onRefused(view, movable.firstOrNull { it.view === view }?.text)
        }
        movableViews = movable.map { it.view }
        ids = movable.mapNotNull { TabReorderMath.idOf(it.tag) }
        from = movableViews.indexOf(view)
        target = from
        startScrollX = tabs.scrollX
        dragging = view
        view.translationZ = view.resources.displayMetrics.density * LIFT_DP
        // The selection's indicator stays where the tab was; hidden, the
        // held tab carries the selection.
        // Not Color.TRANSPARENT, which the bar takes for "no tint" and draws
        // the indicator in its drawable's own white.
        tabs.setSelectedTabIndicatorColor(HIDDEN_INDICATOR)
        indicatorHidden = true
        // The press the tab's own handling never sees the end of.
        view.isPressed = false
        view.cancelLongPress()
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    // The held tab under the finger, kept within the movable tabs' span, and
    // the tabs between its old and new place moved over by its width.
    private fun follow(rawX: Float, rawY: Float) {
        val view = dragging?.takeIf { from in movableViews.indices } ?: return
        if (tabs.rows != null) {
            tabs.carry(view, rawX - downRawX, rawY - downRawY, movableViews, from)?.let { move ->
                if (move.slot != target) tabs.makeRoom(move, view, animationMs(SHIFT_MS))
                target = move.slot
            }
            return
        }
        // Nebula: worked out from the bar's start, so a mirrored
        // (right-to-left) bar moves the right way and its span never turns
        // inside out, which crashed the drag.
        val rtl = tabs.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val step = TabReorderMath.step(
            movableViews.map { it.left }, movableViews.map { it.right }, from,
            rawX - downRawX + (tabs.scrollX - startScrollX), rtl
        )
        view.translationX = step.offset
        target = step.target
        // The tabs passed step aside by the held tab's width, mirrored on a
        // right-to-left bar.
        val width = if (rtl) -view.width.toFloat() else view.width.toFloat()
        movableViews.forEachIndexed { i, other ->
            if (other === view) return@forEachIndexed
            val shift = when {
                i in (from + 1)..target -> -width
                i in target until from -> width
                else -> 0f
            }
            if (other.translationX != shift) {
                other.animate().translationX(shift).setDuration(animationMs(SHIFT_MS)).setInterpolator(Motion.MOVE)
                    .start()
            }
        }
    }

    private fun edgeStepAt(rawX: Float): Int {
        if (tabs.rows != null) return 0
        val location = IntArray(2)
        tabs.getLocationOnScreen(location)
        val zone = tabs.resources.displayMetrics.density * EDGE_ZONE_DP
        val step = (tabs.resources.displayMetrics.density * EDGE_STEP_DP).toInt()
        return when {
            rawX < location[0] + zone -> -step
            rawX > location[0] + tabs.width - zone -> step
            else -> 0
        }
    }

    private fun drop(cancelled: Boolean) {
        tabs.removeCallbacks(edgeScroll)
        edgeStep = 0
        // Let go anywhere on the bar, the tab lands (back in its place, if
        // need be); a gesture the system took is no drop.
        if (!cancelled) Haptics.drop(tabs, landed = true)
        val moved = !cancelled && target != from
        if (!moved) {
            reset()
            return
        }
        onMoved(TabReorderMath.moved(ids, from, target))
        // Fallback for a store that never answers with the new order.
        tabs.postDelayed({ if (dragging == null && tabs.isAttachedToWindow) reset() }, RESET_FALLBACK_MS)
        dragging = null
    }

    private companion object {
        const val LIFT_DP = 6
        const val HIDDEN_INDICATOR = 0x00000001
        const val SHIFT_MS = Motion.REORDER_SHIFT_MS
        const val EDGE_ZONE_DP = 40
        const val EDGE_STEP_DP = 6
        const val RESET_FALLBACK_MS = 600L
    }
}
