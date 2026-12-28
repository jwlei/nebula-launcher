package com.supernova.launcher.ui

import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.view.children
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.widget.WidgetResizeFrame
import kotlin.math.hypot

// Nebula: a hold on the part of a widget that Fine positioning put past its
// page's cells: over the first row, where the page's padding and the strip
// beside the camera are, or over a side. The widget is drawn there and gets
// no touch, as Android looks for a view only inside its parents, so one put
// wholly above the page could not be taken hold of again.
//
// Observes the activity's stream and takes nothing from it: a swipe there
// does what it did. A finger that stays for a long press is told to `hold`,
// with the widget's view on its page, and one lifted before that, where it
// came down, is handed to the widget as a tap of its own, so a button on that
// part of it works. The status bar, while shown, takes its own touches: the
// launcher never hears of those.
class OverhangHold(
    private val pager: ViewPager2,
    // Whether the home page is what a press lands on.
    private val free: () -> Boolean,
    // Whether its layout may be changed: a locked one still takes a tap.
    private val mayHold: () -> Boolean,
    // The widget an item on the page is, null for anything else.
    private val widget: (itemId: String) -> LauncherItem?,
    // What lies over the page there and has holds of its own.
    private val bars: () -> List<OverhangHit.Box>,
    private val hold: (LauncherItem, View) -> Unit
) {

    private val slop = ViewConfiguration.get(pager.context).scaledTouchSlop
    private var pressed: Pair<LauncherItem, View>? = null
    private var downX = 0f
    private var downY = 0f
    private val held = Runnable(::fire)

    fun onTouch(ev: MotionEvent) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> press(ev)
            MotionEvent.ACTION_MOVE -> if (hypot(ev.x - downX, ev.y - downY) > slop) letGo()
            MotionEvent.ACTION_UP -> {
                val tapped = pressed?.second
                letGo()
                if (tapped != null && atRest() && tapped.isShown) tap(tapped, ev)
            }
            else -> letGo()
        }
    }

    private fun press(ev: MotionEvent) {
        letGo()
        val hit = if (atRest()) under(ev.rawX.toInt(), ev.rawY.toInt()) else null
        if (hit == null) return
        pressed = hit
        downX = ev.x
        downY = ev.y
        pager.postDelayed(held, ViewConfiguration.getLongPressTimeout().toLong())
    }

    private fun letGo() {
        if (pressed == null) return
        pager.removeCallbacks(held)
        pressed = null
    }

    private fun fire() {
        val (item, view) = pressed ?: return
        pressed = null
        val shown = view.isShown && pager.hasWindowFocus()
        if (atRest() && mayHold() && shown) hold(item, view)
    }

    // A press and a lift on the widget, where the finger was, in its own
    // pixels: what it would have had of the tap inside the page's cells.
    private fun tap(view: View, up: MotionEvent) {
        val at = IntArray(2).also(view::getLocationOnScreen)
        val (x, y) = up.rawX - at[0] to up.rawY - at[1]
        val steps = listOf(MotionEvent.ACTION_DOWN to up.downTime, MotionEvent.ACTION_UP to up.eventTime)
        steps.forEach { (action, time) ->
            val event = MotionEvent.obtain(up.downTime, time, action, x, y, 0)
            view.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    private fun atRest() = pager.scrollState == ViewPager2.SCROLL_STATE_IDLE && free()

    private fun under(x: Int, y: Int): Pair<LauncherItem, View>? {
        val canvas = pager.currentWorkspaceCanvas() ?: return null
        val widgets = canvas.children.filter { it !is WidgetResizeFrame && it.isShown }.mapNotNull { child ->
            (child.getTag(R.id.tag_item_id) as? String)?.let(widget)?.let { (it to child) to OverhangHit.Box.of(child) }
        }
        return OverhangHit.at(x, y, OverhangHit.Box.of(canvas), widgets.toList(), bars())
    }
}
