package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.PopupWindow

// Nebula: a menu's window, whose touches are heard whoever intercepts them: a
// menu with shortcuts to drag, or a widget's, has a listener of its own.
internal class HeardWindow(content: View, private val heard: (MotionEvent) -> Unit) :
    PopupWindow(content, WRAP_CONTENT, WRAP_CONTENT, false) {

    init {
        setTouchInterceptor(null)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun setTouchInterceptor(l: View.OnTouchListener?) = super.setTouchInterceptor { view, event ->
        heard(event)
        l?.onTouch(view, event) == true
    }
}
