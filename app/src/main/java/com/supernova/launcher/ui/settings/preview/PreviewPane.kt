package com.supernova.launcher.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import com.supernova.launcher.ui.settings.PreviewSwipe

// The pinned preview's frame under the section toolbar. For the Home screen
// page it shows the real wallpaper behind its preview: the
// settings window then shows the wallpaper under itself (SettingsActivity),
// and the pane clears its own rectangle to transparent before drawing its
// children, wiping out the screen background painted beneath it. That is how
// a SurfaceView punches its hole, and it works because nothing between here
// and the window draws into a layer of its own.
class PreviewPane @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    var showsWallpaper = false
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    // Nebula: the wallpaper's picture a preview stands on (SettingsPreviewView
    // .pane), over the whole card. On the preview alone, which the card is
    // taller than, the window's own wallpaper showed above and below it.
    var picture: Drawable? = null
        set(value) {
            if (field === value) return
            field?.callback = null
            field = value
            value?.callback = this
            value?.setBounds(0, 0, width, height)
            invalidate()
        }

    // Nebula: a swipe up or down that starts on the preview, wherever on it
    // (PreviewFold). What it shows keeps its taps and its sideways swipes.
    internal var onSwipe: ((PreviewSwipe.Way) -> Unit)? = null
    private val swipe = PreviewSwipe(ViewConfiguration.get(context).scaledTouchSlop)

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = swiped(ev)

    // A touch nothing in the preview took: kept, to see where it goes.
    @SuppressLint("ClickableViewAccessibility") // The chevron is its button.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) swiped(event)
        return onSwipe != null
    }

    // The app bar the pane sits in takes a drag up or down that starts on it
    // for its own (AppBarLayout's behaviour), though it has nothing to
    // scroll: it is told to leave this touch.
    private fun swiped(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            swipe.down(ev.x, ev.y)
            if (onSwipe != null) parent?.requestDisallowInterceptTouchEvent(true)
        }
        val way = if (ev.actionMasked == MotionEvent.ACTION_MOVE) swipe.moved(ev.x, ev.y) else null
        way?.let { onSwipe?.invoke(it) }
        return way != null
    }

    // Nebula: given a height (folded, PreviewFold), its preview keeps its own
    // and is cut off at the pane's foot: the strip shows the top of it.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.EXACTLY) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        setMeasuredDimension(measuredWidth, MeasureSpec.getSize(heightMeasureSpec))
    }

    override fun verifyDrawable(who: Drawable): Boolean = who === picture || super.verifyDrawable(who)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        picture?.setBounds(0, 0, w, h)
    }

    override fun dispatchDraw(canvas: Canvas) {
        if (showsWallpaper) canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        picture?.draw(canvas)
        super.dispatchDraw(canvas)
    }
}
