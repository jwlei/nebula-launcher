package com.jwlei.nebula.ui

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.core.graphics.withTranslation

// Nebula: a padlock drawn so that its shackle can move: 0 is shut, 1 swung
// open, and a little past that is it springing. ic_padlock is the same shape.
internal class PadlockGlyph(private val sizePx: Int) : Drawable() {
    private val body = Path().apply {
        fillType = Path.FillType.EVEN_ODD
        addRoundRect(BODY_LEFT, BODY_TOP, BODY_RIGHT, BODY_BOTTOM, CORNER, CORNER, Path.Direction.CW)
        addCircle(GRID / 2, KEYHOLE_Y, KEYHOLE_R, Path.Direction.CW)
    }
    private val shackle = Path().apply {
        moveTo(FOOT_LEFT, FOOT_Y)
        lineTo(FOOT_LEFT, BEND_Y)
        arcTo(FOOT_LEFT, BEND_Y - BEND_R, FOOT_RIGHT, BEND_Y + BEND_R, HALF_TURN, HALF_TURN, false)
        lineTo(FOOT_RIGHT, FOOT_Y)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = THICK
    }

    var open = 0f
        set(value) {
            field = value
            invalidateSelf()
        }

    fun ink(color: Int) {
        fill.color = color
        line.color = color
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        canvas.withTranslation(bounds.left.toFloat(), bounds.top.toFloat()) {
            scale(bounds.width() / GRID, bounds.height() / GRID)
            drawPath(body, fill)
            // It lifts and turns about the leg that stays in.
            translate(0f, -LIFT * open)
            rotate(SWING * open, FOOT_RIGHT, BODY_TOP)
            drawPath(shackle, line)
        }
    }

    override fun getIntrinsicWidth(): Int = sizePx
    override fun getIntrinsicHeight(): Int = sizePx

    override fun setTintList(tint: ColorStateList?) {
        if (tint != null) ink(tint.defaultColor)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(filter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val GRID = 24f
        const val BODY_LEFT = 4f
        const val BODY_TOP = 8f
        const val BODY_RIGHT = 20f
        const val BODY_BOTTOM = 22f
        const val CORNER = 2f
        const val KEYHOLE_Y = 15f
        const val KEYHOLE_R = 2f
        const val THICK = 1.9f
        const val BEND_Y = 6f
        const val BEND_R = 4.05f
        const val FOOT_LEFT = GRID / 2 - BEND_R
        const val FOOT_RIGHT = GRID / 2 + BEND_R
        const val FOOT_Y = 8.4f
        const val HALF_TURN = 180f
        const val SWING = 24f
        const val LIFT = 0.8f
    }
}
