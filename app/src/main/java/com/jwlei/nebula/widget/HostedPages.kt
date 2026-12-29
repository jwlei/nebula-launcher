package com.jwlei.nebula.widget

import android.view.MotionEvent
import android.view.View
import com.jwlei.nebula.ui.WidgetStackView
import kotlin.math.abs

// Nebula: a sideways swipe over an open folder that moves sideways, between the
// folder and the home pages. The pages take a swipe at their own slop, before
// what is in them is asked, and a fast one passes both slops in one move. So
// they are held off from the press on, and let back in once the finger has
// gone up or down, or a way the folder has nothing more (HostedContent.turns).
// A stack that turns does this itself (WidgetStackView), and is asked first.
internal class HostedPages(private val host: View, private val slop: Int) {

    private var holding = false
    private val inTurningStack: Boolean get() = (host.parent as? WidgetStackView)?.turns == true
    private var downX = 0f
    private var downY = 0f

    fun onIntercept(ev: MotionEvent, hosted: HostedContent?) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                holding = hosted != null && (hosted.turns(-1f) || hosted.turns(1f)) && !inTurningStack
                if (holding) host.parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.x - downX
                val dy = ev.y - downY
                val moved = abs(dx) > slop || abs(dy) > slop
                if (moved && (abs(dy) >= abs(dx) || hosted?.turns(dx) != true)) release()
            }
        }
    }

    // A hold began a drag: what is round the widget takes the stream.
    fun release() {
        if (holding) host.parent?.requestDisallowInterceptTouchEvent(false)
        holding = false
    }
}
