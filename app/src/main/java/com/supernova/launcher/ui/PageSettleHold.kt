package com.supernova.launcher.ui

import android.view.MotionEvent
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import kotlin.math.abs
import kotlin.math.roundToInt

// Nebula: a press while a home page swipe settles (#29). The pager would take
// it as a new drag of the page still arriving: a tap did nothing, and a
// second quick swipe could land on that page instead of the next, unseen by
// PageSwipeGuard, which judges only a press on a pager at rest. So the rest of
// the settle is hurried and the press held until the page has landed, then
// played back. Put there outright, the page jumps (as TabSettle has it).
//
// Registered with the pager, whose scrolling it follows.
internal class PageSettleHold(
    private val pager: ViewPager2,
    private val replay: (MotionEvent) -> Unit
) : ViewPager2.OnPageChangeCallback() {

    private val held = HeldTouch()
    private val letGo = Runnable(::release)

    // The settle has taken its first step. Before it, the pager still names
    // the page the swipe began on as its current one.
    private var settling = false

    // A press played back goes through, wherever the pager is.
    private var replaying = false

    // Every touch event, before it reaches a view; true while it is held.
    // onPages: whether this press is one on the home pages.
    fun onTouch(ev: MotionEvent, onPages: (MotionEvent) -> Boolean): Boolean =
        held.take(ev) { settling && !replaying && onPages(ev) && hurry() }

    override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
        settling = pager.scrollState == ViewPager2.SCROLL_STATE_SETTLING
    }

    override fun onPageScrollStateChanged(state: Int) {
        settling = false
        // Posted: the list is still inside its last step here, and a loop
        // going back to its middle copy has yet to be laid out.
        if (state == ViewPager2.SCROLL_STATE_IDLE && held.holding) pager.post(letGo)
    }

    // False leaves the press to the pager: a jump over several pages, whose
    // last isn't laid out yet.
    private fun hurry(): Boolean {
        val pages = pager.getChildAt(0) as RecyclerView
        val layout = pages.layoutManager?.takeUnless { it.isSmoothScrolling }
        val left = layout?.findViewByPosition(pager.currentItem)?.let { it.left - pages.paddingLeft } ?: 0
        if (left == 0) return false
        pages.smoothScrollBy(left, 0, Motion.OUT, hurryMs(abs(left), pages.width))
        // Should the settle never report its end, the press isn't lost.
        pager.postDelayed(letGo, LONGEST_HOLD_MS)
        return true
    }

    private fun release() {
        pager.removeCallbacks(letGo)
        replaying = true
        held.replay(replay)
        replaying = false
    }

    companion object {
        // How long the rest of a settle may take under a press: less the
        // closer the page is, so a tap as it comes to rest hardly waits.
        fun hurryMs(leftPx: Int, pagePx: Int): Int {
            val far = (leftPx / (pagePx * FULL_HURRY_FROM).coerceAtLeast(1f)).coerceAtMost(1f)
            return (HURRY_MS * far).roundToInt().coerceAtLeast(FRAME_MS)
        }

        // As a drawer tab's (DrawerController.TAB_HURRY_MS).
        private const val HURRY_MS = 80
        // The part of a page left from which it takes all of that.
        private const val FULL_HURRY_FROM = 0.25f
        private const val FRAME_MS = 16
        private const val LONGEST_HOLD_MS = 200L
    }
}
