package com.supernova.launcher.ui

import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import kotlin.math.abs

// Nebula: a swipe sideways over a sheet's list turns to the tab beside the
// one showing, as a tap on that tab does: the tabs are at the sheet's head,
// out of a thumb's reach on a tall phone. The list takes the touch from its
// rows once the finger has gone sideways: a row is as wide as the list, and
// would count a swipe that ends on it as a tap. A scroll up and down and a
// tap are what they were, and so is a held widget's drag: a finger that has
// rested for a long press is the row's.
object TabSwipe {

    // The tab a swipe turns to; `tab` itself for none. Leftwards is the next
    // one, as on a pager. A swipe counts when it went `far` and more sideways
    // than up or down by SIDEWAYS to one; at either end it turns nowhere.
    fun turned(tab: Int, count: Int, dx: Float, dy: Float, far: Float): Int {
        if (!sideways(dx, dy, far) || count < 2) return tab
        return (if (dx < 0) tab + 1 else tab - 1).coerceIn(0, count - 1)
    }

    fun sideways(dx: Float, dy: Float, far: Float): Boolean = abs(dx) >= far && abs(dx) >= abs(dy) * SIDEWAYS

    // On while the tabs show: one tab alone has nowhere to turn.
    fun attach(list: RecyclerView, tabs: TabLayout) {
        list.addOnItemTouchListener(Swipes(list, tabs))
    }

    private class Swipes(list: RecyclerView, private val tabs: TabLayout) : RecyclerView.SimpleOnItemTouchListener() {
        private val far = FAR_DP * list.resources.displayMetrics.density
        private val slop = ViewConfiguration.get(list.context).scaledTouchSlop.toFloat()
        private val held = ViewConfiguration.getLongPressTimeout()
        private var downX = 0f
        private var downY = 0f

        // Taken from the rows once it is a swipe and no long press.
        override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                downX = e.x
                downY = e.y
            }
            return e.actionMasked == MotionEvent.ACTION_MOVE && tabs.isShown &&
                e.eventTime - e.downTime < held && sideways(e.x - downX, e.y - downY, slop)
        }

        override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
            if (e.actionMasked != MotionEvent.ACTION_UP) return
            val to = turned(tabs.selectedTabPosition, tabs.tabCount, e.x - downX, e.y - downY, far)
            if (to != tabs.selectedTabPosition) tabs.getTabAt(to)?.select()
        }
    }

    private const val FAR_DP = 64

    // Twice as far sideways as up or down.
    private const val SIDEWAYS = 2f
}
