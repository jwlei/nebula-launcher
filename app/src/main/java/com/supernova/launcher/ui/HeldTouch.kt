package com.supernova.launcher.ui

import android.view.MotionEvent

// Nebula: a press on something still settling, kept with what follows it
// until that has come to rest, then played back through the window: a drawer
// tab (DrawerController.holdTouch) or a home page (PageSettleHold).
internal class HeldTouch {
    private val events = mutableListOf<MotionEvent>()

    var holding = false
        private set

    // Every touch event, before it reaches a view; true while it is held.
    // starts: whether this press is to wait, asked on a press alone.
    fun take(ev: MotionEvent, starts: () -> Boolean): Boolean {
        val hold = holding || (ev.actionMasked == MotionEvent.ACTION_DOWN && starts())
        if (hold) {
            holding = true
            events += MotionEvent.obtain(ev)
        }
        return hold
    }

    fun replay(to: (MotionEvent) -> Unit) {
        holding = false
        val held = events.toList()
        events.clear()
        held.forEach {
            to(it)
            it.recycle()
        }
    }
}
