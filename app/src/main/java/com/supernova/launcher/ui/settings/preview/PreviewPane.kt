package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.widget.FrameLayout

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
