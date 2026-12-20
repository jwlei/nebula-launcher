package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.util.AttributeSet
import android.widget.LinearLayout

// A rounded hole through a sheet: before drawing its children it clears its
// own rounded box in the sheet's (translucent) window, wiping out the sheet
// painted beneath it, so what lies under the window shows through - the
// wallpaper, when the launcher's content behind is faded out (AppEditSheet).
// The settings Home preview clears its pane the same way; it holds while
// nothing between here and the window draws into a layer of its own.
class WallpaperWell @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private val shape = Path()
    private val radius = RADIUS_DP * resources.displayMetrics.density

    // Nebula: a colour laid over the hole, 0 for none: the drawer's, for an
    // item that lies on the drawer and not on the wallpaper (EditPreviewLook).
    var wash: Int = 0
        set(value) {
            field = value
            invalidate()
        }

    init {
        setWillNotDraw(false)
    }

    override fun dispatchDraw(canvas: Canvas) {
        box.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(box, radius, radius, clear)
        if (wash != 0) {
            fill.color = wash
            canvas.drawRoundRect(box, radius, radius, fill)
        }
        // Nebula: what a child draws past itself (a dock's shadow, with the
        // well's clipping off) stops at the well's rounded edge.
        shape.rewind()
        shape.addRoundRect(box, radius, radius, Path.Direction.CW)
        val saved = canvas.save()
        canvas.clipPath(shape)
        super.dispatchDraw(canvas)
        canvas.restoreToCount(saved)
    }

    private companion object {
        const val RADIUS_DP = 20f
    }
}
