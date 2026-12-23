package com.supernova.launcher.ui

import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.recyclerview.widget.RecyclerView

// Nebula: a tap in a list where it has nothing. The list takes such a tap
// itself, so no click listener under it ever hears one. itemAt: what counts
// as something there, a row unless the list says otherwise.
class EmptyTaps(
    list: RecyclerView,
    private val itemAt: (Float, Float) -> View? = list::findChildViewUnder,
    private val onTap: () -> Unit
) : RecyclerView.SimpleOnItemTouchListener() {

    private val taps = GestureDetector(
        list.context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (itemAt(e.x, e.y) == null) onTap()
                return false
            }
        }
    ).apply { setIsLongpressEnabled(false) }

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        taps.onTouchEvent(e)
        return false
    }
}
