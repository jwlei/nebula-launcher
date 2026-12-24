package com.supernova.launcher.widget

import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Path
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import com.supernova.launcher.ui.backdrop.ShadowPainter
import com.supernova.launcher.ui.theme.SurfaceShadows

// Nebula: a widget's background shadow that falls another way than down
// (WidgetShadow.direction), painted round the widget's outline as a surface's
// own shadow is (ShadowPainter): a lift's can only fall down. Cutting the view
// at its outline would cut the shadow off, so its content is cut at that shape
// here instead. It reaches past the view, so its parent stops clipping it.
internal class BackShadow {
    var shadow: SurfaceShadows.Painted? = null

    private val painter = ShadowPainter()
    private val shape = Path()
    private val outline = Outline()
    private val box = Rect()

    // Paints it under the view, and gives the shape its content is to be
    // cut at; null with none to paint.
    fun under(canvas: Canvas, view: View, provider: ViewOutlineProvider): Path? {
        val shadow = shadow ?: return null
        (view.parent as? ViewGroup)?.takeIf { it.clipChildren }?.clipChildren = false
        outline.setEmpty()
        provider.getOutline(view, outline)
        if (!outline.getRect(box)) box.set(0, 0, view.width, view.height)
        val radius = outline.radius.coerceAtLeast(0f)
        shape.rewind()
        shape.addRoundRect(
            box.left.toFloat(), box.top.toFloat(), box.right.toFloat(), box.bottom.toFloat(),
            radius, radius, Path.Direction.CW
        )
        painter.draw(canvas, shape, shadow, OPAQUE)
        return shape
    }

    private companion object {
        const val OPAQUE = 255
    }
}
