package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView

// Nebula: the drawer list's header, with a pull down of its own while it stands
// over the Horizontal pages (DrawerHeaderRide). The sheet's behavior leaves a
// press inside a scrolling list's bounds to that list, and goes by the bounds
// alone: over the pager it waited for a scroll the row's icons never send, and
// a pull on them closed nothing. The pages have the same trouble and close the
// drawer by a touch listener; the header takes the same one. Where it is laid
// out, or in the list, the behavior closes the drawer as it always did.
@SuppressLint("ViewConstructor")
internal class DrawerHeaderRow(
    context: Context,
    private val pages: RecyclerView,
    private val pull: RecyclerView.OnItemTouchListener,
    // The drawer is on its way out: Zoom and Fade close at once, with no pull
    // to follow, and the icon under the finger mustn't open as it lifts.
    private val leaving: () -> Boolean
) : LinearLayout(context) {

    private var overPages = false
    private var taken = false

    // A tap and a long press stay the icons' own: the pull starts past the
    // slop, and a held icon's menu keeps its parents out (LiveDragController).
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) overPages = translationY > 0f
        taken = overPages &&
            (pull.onInterceptTouchEvent(pages, ev) || (ev.actionMasked == MotionEvent.ACTION_MOVE && leaving()))
        return taken
    }

    // No click of its own.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!taken) return super.onTouchEvent(event)
        pull.onTouchEvent(pages, event)
        return true
    }
}
