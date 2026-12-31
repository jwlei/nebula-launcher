package com.jwlei.nebula.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.ViewCompat
import androidx.core.view.ancestors
import com.google.android.material.bottomsheet.BottomSheetBehavior

// Nebula: where edit mode's sheet of widgets and shortcuts rests after a swipe
// on its list. Told to close from any height (skipCollapsed), Material's own
// closes it on any scroll that doesn't end upwards: a sheet part way up went
// away when its list was scrolled back up, or a swipe up ended a hair down.
class AddSheetBehavior<V : View>(context: Context, attrs: AttributeSet?) : BottomSheetBehavior<V>(context, attrs) {

    private var swipe: ListSwipe? = null
    private val density = context.resources.displayMetrics.density

    override fun onStartNestedScroll(
        coordinatorLayout: CoordinatorLayout, child: V, directTargetChild: View, target: View, axes: Int, type: Int
    ): Boolean {
        // The layout tells every sheet in it of every list's scroll: the drawer's
        // too, which opened this one, hidden, with nothing in it (#62).
        if (type == ViewCompat.TYPE_TOUCH && target.ancestors.any { it === child }) {
            swipe = ListSwipe(child.top, open = child.top <= expandedOffset, atTop = !target.canScrollVertically(-1))
        }
        return super.onStartNestedScroll(coordinatorLayout, child, directTargetChild, target, axes, type)
    }

    override fun onNestedPreScroll(
        coordinatorLayout: CoordinatorLayout, child: V, target: View, dx: Int, dy: Int, consumed: IntArray, type: Int
    ) {
        if (type == ViewCompat.TYPE_TOUCH && dy != 0) swipe?.scrolled = true
        super.onNestedPreScroll(coordinatorLayout, child, target, dx, dy, consumed, type)
    }

    override fun onNestedPreFling(
        coordinatorLayout: CoordinatorLayout, child: V, target: View, velocityX: Float, velocityY: Float
    ): Boolean {
        // A fling's velocity is the list's: up where the finger goes down.
        swipe?.velocityDp = -velocityY / density
        return super.onNestedPreFling(coordinatorLayout, child, target, velocityX, velocityY)
    }

    override fun onStopNestedScroll(coordinatorLayout: CoordinatorLayout, child: V, target: View, type: Int) {
        val rest = swipe?.takeIf { type == ViewCompat.TYPE_TOUCH && it.scrolled }?.restAt(child.top, density)
        if (type == ViewCompat.TYPE_TOUCH) swipe = null
        // Its own end of the scroll first; where it sends the sheet is then
        // put right, before a frame of it is drawn.
        super.onStopNestedScroll(coordinatorLayout, child, target, type)
        if (rest != null && child.top > expandedOffset) state = rest
    }
}

// One swipe on the sheet's list: from where the sheet was (its top, all the way
// open or not), and whether the list was at its top then.
internal class ListSwipe(private val from: Int, private val open: Boolean, private val atTop: Boolean) {
    var scrolled = false
    // The finger's as it let go, down the screen above 0.
    var velocityDp = 0f

    // Up opens it all the way. Down closes it, by a flick or far enough, but
    // only where the swipe had no list to scroll first. Else back it goes.
    fun restAt(top: Int, density: Float): Int {
        val movedDp = (top - from) / density
        val closes = atTop && movedDp > 0 && velocityDp > -FLICK_DP &&
            (movedDp >= CLOSE_DP || velocityDp >= FLICK_DP)
        return when {
            closes -> BottomSheetBehavior.STATE_HIDDEN
            open || movedDp < 0 -> BottomSheetBehavior.STATE_EXPANDED
            else -> BottomSheetBehavior.STATE_COLLAPSED
        }
    }

    private companion object {
        const val CLOSE_DP = 96f
        // Per second.
        const val FLICK_DP = 300f
    }
}
