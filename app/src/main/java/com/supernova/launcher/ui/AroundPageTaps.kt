package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.graphics.Rect
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isGone
import androidx.viewpager2.widget.ViewPager2
import kotlin.math.abs

// Nebula: a touch around the page edit mode holds shrunk, which the pager
// doesn't get: a tap on a page beside it turns to that page, a sideways swipe
// turns the pages as one on the page itself does, and a tap anywhere else
// leaves edit mode, as one on the page's own empty space. The root only hears
// a press nothing in it took, so never one on the page, a button or an Undo
// bar, nor the end of a swipe or a drag that began on one.
class AroundPageTaps(
    private val root: ViewGroup,
    private val pager: ViewPager2,
    private val editMode: HomeEditController,
    onTap: () -> Unit
) {

    // A press that moves, is held or gets a second finger is no tap.
    private val taps = GestureDetector(
        root.context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (!turnTo(e)) onTap()
                return true
            }

            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
                if (!swiped && abs(distanceX) > abs(distanceY)) swiped = pager.beginFakeDrag()
                if (pager.isFakeDragging) pager.fakeDragBy(-distanceX * pagerPerFinger())
                return true
            }
        }
    )
    private val place = Rect()

    // The press under way began in the empty area.
    private var following = false

    // It has turned the pages. A swipe that something else ended (turnTo)
    // stays ended: the press doesn't take the pages up again.
    private var swiped = false

    // Nothing for a screen reader to click here: Back leaves edit mode, and
    // the pager itself scrolls to the page beside.
    @SuppressLint("ClickableViewAccessibility")
    fun attach() = root.setOnTouchListener { _, event -> onTouch(event) }

    private fun onTouch(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            following = editMode.isOpen && onEmpty(event)
            swiped = false
        }
        if (!following) return false
        taps.onTouchEvent(event)
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            following = false
            if (pager.isFakeDragging) pager.endFakeDrag()
        }
        return true
    }

    private fun turnTo(event: MotionEvent): Boolean {
        val side = editMode.stage?.pageAt(event.x, event.y) ?: 0
        if (side == 0) return false
        val forward = if (root.layoutDirection == View.LAYOUT_DIRECTION_RTL) -side else side
        pager.turnTo(pager.currentItem + forward, editMode.scrollsPages)
        return true
    }

    // The pager's own px for each the finger moves, for the small pages to
    // keep up with it.
    private fun pagerPerFinger(): Float {
        val apart = editMode.stage?.carousel()?.offset(1f) ?: 0f
        return if (apart > 0f) pager.width / apart else 1f
    }

    private fun onEmpty(event: MotionEvent): Boolean = editMode.takenPlaces
        .filter { it.isAttachedToWindow && !it.isGone }
        .none { view ->
            place.set(0, 0, view.width, view.height)
            root.offsetDescendantRectToMyCoords(view, place)
            place.contains(event.x.toInt(), event.y.toInt())
        }
}

// Nebula: turns the home screen's pager to a page. The swipe above is a fake
// drag, and ViewPager2 throws from setCurrentItem while one runs: Home, Back
// or a stored change landing under the finger would crash. So whatever turns
// the home pager ends that swipe first, by coming through here (SourceRulesTest).
fun ViewPager2.turnTo(item: Int, smooth: Boolean) {
    if (isFakeDragging) endFakeDrag()
    setCurrentItem(item, smooth)
}
