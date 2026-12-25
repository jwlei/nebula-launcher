package com.supernova.launcher.ui.backdrop

import android.graphics.Canvas
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the popup menu's plate, with a small arrow on its edge to what the
// menu was opened from (PointedDrawable draws it). The plate gives up the
// arrow's height of its bounds on that side. A clear colour still shows the
// blur (clearToo): a menu at no opacity is the blur alone.
class BubbleDrawable(color: Int, cornerPx: Float) : PointedDrawable(SurfaceId.POPUP, clearToo = true) {

    init {
        setColor(color)
        cornerRadius = cornerPx
    }

    // Where the plate ends as the menu unrolls, down its bounds; null for all
    // of them. Its border, shadow and corners go round what shows.
    var shown: IntRange? = null
        set(value) {
            field = value
            invalidateSelf()
        }

    override fun draw(canvas: Canvas) {
        val part = shown ?: return super.draw(canvas)
        val whole = copyBounds()
        setBounds(whole.left, whole.top + part.first, whole.right, whole.top + part.last)
        super.draw(canvas)
        bounds = whole
    }
}
