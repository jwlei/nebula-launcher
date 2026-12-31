package com.jwlei.nebula.ui

import android.graphics.Rect
import android.view.MotionEvent
import android.view.TouchDelegate
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import com.jwlei.nebula.databinding.DialogDesktopGridBinding

// Nebula: more room to touch a small button, with nothing on screen moving.
// The parent takes the touches none of its children took and hands each to
// the button whose grown area holds it; a TouchDelegate serves one button
// only, so the parent's holds one area per button. The areas are worked out
// again each time the parent lays out (TouchRoomMath): towards 48dp, never
// past the parent's edge nor past the midpoint to another target.
object TouchRoom {

    private const val LEAST_DP = 48

    // targets: the buttons to grow, read at each layout (a bar's buttons come
    // and go); each must sit inside parent. others: what holds them back
    // without growing, as a bar or a text field beside them.
    fun attach(parent: ViewGroup, others: () -> List<View> = { emptyList() }, targets: () -> List<View>) {
        val areas = Areas(parent)
        parent.touchDelegate = areas
        parent.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            areas.grown = areasOf(parent, targets(), others())
        }
    }

    // A search bar set thinner than a finger needs (SearchBarHeight), and its
    // buttons: they answer over and under it too, where nothing in parent
    // has the touch. Up to date with each layout of parent.
    fun attachBar(parent: ViewGroup, bar: ViewGroup, buttons: () -> List<View>) {
        val areas = Areas(parent)
        parent.touchDelegate = areas
        parent.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            areas.grown = if (shownIn(parent, bar)) barAreas(parent, bar, buttons()) else emptyList()
        }
    }

    private fun barAreas(parent: ViewGroup, bar: ViewGroup, buttons: List<View>): List<Pair<Rect, View>> {
        val inBar = areasOf(bar, buttons, emptyList())
        val boxes = TouchRoomMath.bar(
            boxIn(parent, bar),
            inBar.map { (area, _) -> TouchRoomMath.Box(area.left, area.top, area.right, area.bottom) },
            TouchRoomMath.Box(0, 0, parent.width, parent.height),
            parent.dp(LEAST_DP)
        )
        return boxes.zip(inBar.map { it.second } + bar) { box, view ->
            Rect(box.left, box.top, box.right, box.bottom) to view
        }
    }

    // The grid dialog's two counts, each a minus and a plus in its row.
    fun grid(binding: DialogDesktopGridBinding) {
        pair(binding.rowsDown, binding.rowsUp)
        pair(binding.colsDown, binding.colsUp)
    }

    private fun pair(down: View, up: View) = attach(down.parent as ViewGroup) { listOf(down, up) }

    private fun areasOf(parent: ViewGroup, targets: List<View>, others: List<View>): List<Pair<Rect, View>> {
        val shown = targets.filter { shownIn(parent, it) }
        val grown = TouchRoomMath.grow(
            shown.map { boxIn(parent, it) },
            others.filter { shownIn(parent, it) }.map { boxIn(parent, it) },
            TouchRoomMath.Box(0, 0, parent.width, parent.height),
            parent.dp(LEAST_DP)
        )
        return shown.zip(grown) { view, box -> Rect(box.left, box.top, box.right, box.bottom) to view }
    }

    // Laid out and visible all the way up to parent (which also says it is
    // inside parent at all).
    private fun shownIn(parent: ViewGroup, view: View): Boolean {
        var at: View? = view
        while (at != null && at !== parent && at.isVisible) at = at.parent as? View
        return at === parent && view.width > 0 && view.height > 0
    }

    private fun boxIn(parent: ViewGroup, view: View): TouchRoomMath.Box {
        val rect = Rect(0, 0, view.width, view.height)
        parent.offsetDescendantRectToMyCoords(view, rect)
        return TouchRoomMath.Box(rect.left, rect.top, rect.right, rect.bottom)
    }

    // One parent's areas. A press keeps the button it started on until it
    // ends, even when a layout (a stepper's new value) brings new areas.
    private class Areas(parent: View) : TouchDelegate(Rect(), parent) {
        var grown: List<Pair<Rect, View>> = emptyList()
        private var active: TouchDelegate? = null

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                val x = event.x.toInt()
                val y = event.y.toInt()
                active = grown.firstOrNull { (area, _) -> area.contains(x, y) }
                    ?.let { (area, view) -> TouchDelegate(area, view) }
            }
            val delegate = active ?: return false
            val handled = delegate.onTouchEvent(event)
            val action = event.actionMasked
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) active = null
            return handled
        }
    }
}
