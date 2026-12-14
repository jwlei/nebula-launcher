package com.supernova.launcher.ui.backdrop

import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import androidx.core.graphics.withClip
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the popup menu's plate, with a small arrow on its edge to what the
// menu was opened from. One shape: the blur, the colour, the border and the
// shadow all run through the arrow. Without one it draws as its parent does.
class BubbleDrawable(color: Int, private val cornerPx: Float) : BackdropDrawable(SurfaceId.POPUP) {

    // up: on the top edge, pointing up, else on the bottom. tipX: in this
    // drawable. The plate gives up heightPx of its bounds on that side.
    data class Arrow(val up: Boolean, val tipX: Float, val heightPx: Float) {
        val halfWidth: Float get() = halfWidth(heightPx)
    }

    var arrow: Arrow? = null
        set(value) {
            field = value
            invalidateSelf()
        }

    private val bubble = Path()
    private val pointer = Path()
    private val body = RectF()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private var strokePx = 0
    private var strokeColor = 0

    init {
        setColor(color)
        cornerRadius = cornerPx
    }

    // Kept, as a GradientDrawable doesn't tell its stroke.
    override fun setStroke(width: Int, color: Int) {
        super.setStroke(width, color)
        strokePx = width
        strokeColor = color
    }

    override fun draw(canvas: Canvas) {
        val at = arrow
        if (at == null) {
            super.draw(canvas)
            return
        }
        shape(at)
        drawBlur(canvas, bubble)
        ink.style = Paint.Style.FILL
        ink.color = color?.defaultColor ?: 0
        canvas.drawPath(bubble, ink)
        if (strokePx > 0) {
            // Inside the edge, as the plain plate's: the outer half of a
            // line twice as wide is clipped off.
            ink.style = Paint.Style.STROKE
            ink.color = strokeColor
            ink.strokeWidth = strokePx * 2f
            canvas.withClip(bubble) { drawPath(bubble, ink) }
        }
    }

    override fun getOutline(outline: Outline) {
        super.getOutline(outline)
        val at = arrow ?: return
        shape(at)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            outline.setPath(bubble)
        } else {
            outline.setRoundRect(
                body.left.toInt(), body.top.toInt(), body.right.toInt(), body.bottom.toInt(), cornerPx
            )
        }
    }

    // The plate and its arrow as one outline.
    private fun shape(at: Arrow) {
        body.set(bounds)
        if (at.up) body.top += at.heightPx else body.bottom -= at.heightPx
        bubble.rewind()
        bubble.addRoundRect(body, cornerPx, cornerPx, Path.Direction.CW)
        // From a pixel inside the plate's edge out to the tip, rounded off.
        val edge = if (at.up) body.top + 1 else body.bottom - 1
        val tip = if (at.up) body.top - at.heightPx else body.bottom + at.heightPx
        val shoulder = tip + (edge - tip) * TIP_SHARE
        val x = bounds.left + at.tipX
        pointer.rewind()
        pointer.moveTo(x - at.halfWidth, edge)
        pointer.lineTo(x - at.halfWidth * TIP_SHARE, shoulder)
        pointer.quadTo(x, tip, x + at.halfWidth * TIP_SHARE, shoulder)
        pointer.lineTo(x + at.halfWidth, edge)
        pointer.close()
        bubble.op(pointer, Path.Op.UNION)
    }

    companion object {
        // How much of the arrow its rounded tip takes.
        private const val TIP_SHARE = 0.3f
        private const val HALF_WIDTH_TO_HEIGHT = 1.15f

        fun halfWidth(heightPx: Float): Float = heightPx * HALF_WIDTH_TO_HEIGHT
    }
}
