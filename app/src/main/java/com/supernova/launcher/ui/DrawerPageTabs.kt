package com.supernova.launcher.ui

import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import kotlin.math.abs

// Nebula: Swipe between tabs in the Horizontal pages style (Supernova #712).
// The pager holds one tab's pages, so a swipe past the last of them goes
// nowhere: this sees that swipe and says which tab it leads to, and
// DrawerController picks that tab as a tap would.
internal object DrawerPageTabs {

    // Kept apart from the lists' own switch (drawerTabsNoSwipe), which is on
    // until turned off; this one is off until turned on.
    fun on(prefs: LauncherPrefs): Boolean = DrawerExtras.of(prefs).drawerPagesSwipeTabs

    // Loop drawer pages, which leaves a tab no last page to swipe past: with
    // tabs to go to, the swipe between them wins.
    fun pagesLoop(prefs: LauncherPrefs, hasTabs: Boolean): Boolean =
        prefs.drawerInfiniteScroll && !(hasTabs && on(prefs))

}

// A finger lifted (dx, dy) from its press, moving sideways at velocityX, that
// first went setOut (SwipeSetOut).
internal data class PageLift(val dx: Float, val dy: Float, val velocityX: Float, val setOut: Float) {

    // Whether it turns a page, as the pager itself decides it
    // (SwipeTurn): flung that way, or past half the width. True
    // forward, false back, null for neither.
    fun turn(width: Int, minFling: Int, rtl: Boolean): Boolean? {
        val fling = if (abs(velocityX) >= minFling) velocityX else 0f
        val side = SwipeTurn.side(dx, fling, setOut, width / 2f)
        return if (side != 0 && abs(dx) > abs(dy)) (side < 0) != rtl else null
    }
}

// Where the drawer is: page of pages in the tab showing (0 of 0 in an empty
// one), and that tab of the bar's.
internal data class PageSpot(val page: Int, val pages: Int, val tab: Int, val tabs: Int) {

    // What a swipe from here does. "Next" is the bar's order, whichever side
    // the next page is on: right to left only changes which finger movement
    // is forward (PageLift.turn).
    fun swiped(forward: Boolean, loopTabs: Boolean): PageMove {
        val next = tab + if (forward) 1 else -1
        return when {
            if (forward) page < pages - 1 else page > 0 -> PageMove.Turn
            tabs < 2 || tab !in 0 until tabs -> PageMove.Stay
            next in 0 until tabs || loopTabs -> PageMove.ToTab(Math.floorMod(next, tabs), lastPage = !forward)
            else -> PageMove.Stay
        }
    }
}

internal sealed interface PageMove {
    // An end with nothing past it.
    data object Stay : PageMove

    // Another page of the same tab, which the pager turns to by itself.
    data object Turn : PageMove

    // lastPage: from the right end, as the page before this one; else its first.
    data class ToTab(val index: Int, val lastPage: Boolean) : PageMove
}

// Watches the pager's own list, and the flat one an empty tab shows in its
// place, without taking the touch. A swipe counts from the page it was
// pressed on, so one that turns to the last page stops there, and each
// press and lift moves one tab at most.
internal class PageTabSwipe(
    // Null while swipes stay in their tab.
    private val spot: () -> PageSpot?,
    private val loopTabs: () -> Boolean,
    // side: where the new tab comes from, 1 the right and -1 the left.
    private val go: (to: PageMove.ToTab, side: Int) -> Unit
) : RecyclerView.SimpleOnItemTouchListener() {

    private var from: PageSpot? = null
    private var downX = 0f
    private var downY = 0f
    private var tracker: VelocityTracker? = null
    private var setOut: SwipeSetOut? = null

    // From the lift until its tab shows: the page left isn't said again
    // (PageSwipeGuard), as the swipe did go somewhere.
    var leaving = false
        private set

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> press(rv, e)
            MotionEvent.ACTION_MOVE -> {
                tracker?.addOnScreen(e)
                setOut?.move(e.rawX)
            }
            MotionEvent.ACTION_UP -> {
                lift(rv, e)
                forget()
            }
            // A pinch or a two-finger swipe is no page turn to judge.
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> forget()
        }
        return false
    }

    private fun press(rv: RecyclerView, e: MotionEvent) {
        forget()
        from = spot() ?: return
        downX = e.rawX
        downY = e.rawY
        tracker = VelocityTracker.obtain().also { it.addOnScreen(e) }
        setOut = SwipeSetOut.ofPager(rv).also { it.down(downX) }
    }

    private fun lift(rv: RecyclerView, e: MotionEvent) {
        val dx = e.rawX - downX
        val to = turned(rv, PageLift(dx, e.rawY - downY, velocityAt(rv, e), setOut?.way ?: 0f))
            ?.let { forward -> from?.swiped(forward, loopTabs()) } as? PageMove.ToTab ?: return
        leaving = true
        // Once the list is done with this lift: the new tab replaces its rows.
        rv.post {
            // Swiped across, an empty tab's button isn't pressed.
            if (!pages(rv)) rv.cancelPendingInputEvents()
            go(to, if (dx < 0) 1 else -1)
            leaving = false
        }
    }

    private fun velocityAt(rv: RecyclerView, e: MotionEvent): Float = tracker?.run {
        addOnScreen(e)
        computeCurrentVelocity(MS_PER_S, rv.maxFlingVelocity.toFloat())
        xVelocity
    } ?: 0f

    // Forward or back, null for no turn. The pager has to have taken the
    // finger, not a pull that closes the drawer; an empty tab's list only
    // ever scrolls up and down.
    private fun turned(rv: RecyclerView, lift: PageLift): Boolean? {
        val taken = !pages(rv) || rv.scrollState == RecyclerView.SCROLL_STATE_DRAGGING
        val rtl = rv.layoutDirection == View.LAYOUT_DIRECTION_RTL
        return if (taken) lift.turn(rv.width, rv.minFlingVelocity, rtl) else null
    }

    private fun pages(rv: RecyclerView): Boolean = rv.layoutManager?.canScrollHorizontally() == true

    private fun forget() {
        from = null
        tracker?.recycle()
        tracker = null
    }

    private companion object {
        const val MS_PER_S = 1000
    }
}
