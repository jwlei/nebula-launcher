package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.graphics.Rect
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.core.view.isGone

// Nebula: a tap in the empty area around the page edit mode holds shrunk, as
// one on the page's own empty space. The root only hears a press nothing in
// it took, so never one on the page, a button or an Undo bar, nor the end of
// a swipe or a drag that began on one.
class AroundPageTaps(
    private val root: ViewGroup,
    private val editMode: HomeEditController,
    onTap: () -> Unit
) {

    // A press that moves, is held or gets a second finger is no tap.
    private val taps = GestureDetector(
        root.context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                onTap()
                return true
            }
        }
    )
    private val place = Rect()

    // The press under way began in the empty area.
    private var following = false

    // Nothing for a screen reader to click here: Back leaves edit mode.
    @SuppressLint("ClickableViewAccessibility")
    fun attach() = root.setOnTouchListener { _, event -> onTouch(event) }

    private fun onTouch(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) following = editMode.isOpen && onEmpty(event)
        if (!following) return false
        taps.onTouchEvent(event)
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) following = false
        return true
    }

    // A dock or search bar that is off is GONE and takes no place.
    private fun onEmpty(event: MotionEvent): Boolean = editMode.takenPlaces
        .filter { it.isAttachedToWindow && !it.isGone }
        .none { view ->
            place.set(0, 0, view.width, view.height)
            root.offsetDescendantRectToMyCoords(view, place)
            place.contains(event.x.toInt(), event.y.toInt())
        }
}
