package com.jwlei.nebula.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.core.graphics.withSave
import com.jwlei.nebula.ui.settings.PreviewSwipe
import kotlin.math.roundToInt

// The pinned preview's frame under the section toolbar. For the Home screen
// page it shows the real wallpaper behind its preview: the
// settings window then shows the wallpaper under itself (SettingsActivity),
// and the pane clears its own rectangle to transparent before drawing its
// children, wiping out the screen background painted beneath it. That is how
// a SurfaceView punches its hole, and it works because nothing between here
// and the window draws into a layer of its own.
// Nebula: its one child is the preview (SettingsPreviewView).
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
    // .pane), over the whole card, or the part of it that is the screen's
    // (screenPart). On the preview alone, which the card is taller than, the
    // window's own wallpaper showed above and below it.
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

    // Nebula: a tap that nothing in the preview took (PreviewStand.onTap).
    internal var onTap: (() -> Unit)? = null
    private val swipe = PreviewSwipe(ViewConfiguration.get(context).scaledTouchSlop)

    // Nebula: folded to a strip, whose every tap is the pane's own.
    internal var folded = false
        set(value) {
            if (field == value) return
            field = value
            (getChildAt(0) as? SettingsPreviewView)?.onStrip(value)
        }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = swiped(ev) || folded

    // A touch nothing in the preview took: kept, to see where it goes.
    @SuppressLint("ClickableViewAccessibility") // The arrow is its button.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) swiped(event)
        if (event.actionMasked == MotionEvent.ACTION_UP && swipe.still) onTap?.invoke()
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

    // Nebula: a preview cut off (folded) is cut by the card's edge, not short
    // of it by the padding.
    init {
        clipToPadding = false
    }

    // Nebula: the most it takes of the page, padding included (PreviewRoom).
    var room = PreviewRoom.NO_LIMIT
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // Nebula: how tall it would be with no limit, as last measured.
    var whole = 0
        private set

    // Nebula: enlarged by a tap, which some previews show more for.
    var enlarged = false
        set(value) {
            field = value
            (getChildAt(0) as? SettingsPreviewView)?.enlarged = value
        }

    // Nebula: on its way between its two sizes.
    var resizing = false
        set(value) {
            if (field == value) return
            field = value
            (getChildAt(0) as? SettingsPreviewView)?.resizing = value
        }

    // Nebula: never over its room, whatever the preview in it asks for. Given
    // a height (folded, PreviewFold), its preview keeps its own and is cut
    // off by the card: the strip shows the top of it, or what it asks for
    // (SettingsPreviewView.stripMiddle).
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val padding = paddingTop + paddingBottom
        val tall = getChildAt(0)?.let { fit(it, width - paddingLeft - paddingRight, padding) } ?: 0
        whole = padding + natural + ((getChildAt(0) as? SettingsPreviewView)?.cutOff ?: 0)
        val wanted = maxOf(tall + padding, suggestedMinimumHeight).coerceAtMost(room)
        setMeasuredDimension(width, resolveSize(wanted, heightMeasureSpec))
    }

    // The preview's height before it is drawn smaller.
    private var natural = 0

    // Lays the preview out at its own height, smaller as a whole where that
    // is over the room; returns the height it is drawn at.
    private fun fit(preview: View, width: Int, padding: Int): Int {
        val most = if (room == PreviewRoom.NO_LIMIT) 0 else room - padding
        val told = MeasureSpec.makeMeasureSpec(most, MeasureSpec.UNSPECIFIED)
        val scale = PreviewRoom.scale(if (most == 0) room else most) { scale ->
            preview.measure(MeasureSpec.makeMeasureSpec((width / scale).roundToInt(), MeasureSpec.EXACTLY), told)
            preview.measuredHeight.also { if (scale == 1f) natural = it }
        }
        preview.pivotX = 0f
        preview.pivotY = 0f
        preview.scaleX = scale
        preview.scaleY = scale
        return preview.drawnHeight()
    }

    // Centred in its card, however short the preview is; one taller than the
    // card is now (folded) stands at the top, or has its own middle there.
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val preview = getChildAt(0) ?: return
        val spare = height - paddingTop - paddingBottom - preview.drawnHeight()
        val y = paddingTop + spare.coerceAtLeast(0) / 2
        preview.layout(paddingLeft, y, paddingLeft + preview.measuredWidth, y + preview.measuredHeight)
        if (preview !is SettingsPreviewView) return
        preview.stripMiddle?.let { middle ->
            val at = y + (middle * preview.scaleY).roundToInt()
            preview.offsetTopAndBottom(PreviewRoom.stripShift(height, at, spare))
        }
        screenPart = preview.screenEdges?.let { (left, right) ->
            ScreenPart.of(width, preview.left + left * preview.scaleX, preview.left + right * preview.scaleX)
        }
        preview.inPart = screenPart != null
        if (folded) preview.keepBarOffArrow()
    }

    // Nebula: the part of the card that stands for the screen, its corners as
    // round as the card's; null for all of it.
    internal var screenPart: ScreenPart? = null
        private set(value) {
            field = value
            shown.rewind()
            if (value == null) return
            outlineProvider.getOutline(this, outline)
            val corner = outline.radius.coerceAtLeast(0f)
            shown.addRoundRect(value.left, 0f, value.right, height.toFloat(), corner, corner, Path.Direction.CW)
        }
    private val shown = Path()
    private val outline = Outline()

    private fun View.drawnHeight(): Int = (measuredHeight * scaleY).roundToInt()

    override fun verifyDrawable(who: Drawable): Boolean = who === picture || super.verifyDrawable(who)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        picture?.setBounds(0, 0, w, h)
    }

    override fun dispatchDraw(canvas: Canvas) {
        canvas.withSave {
            if (screenPart != null) clipPath(shown)
            if (showsWallpaper) drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            picture?.draw(this)
            super.dispatchDraw(this)
        }
    }
}
