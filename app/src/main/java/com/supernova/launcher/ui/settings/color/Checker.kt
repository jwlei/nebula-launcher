package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import com.supernova.launcher.ui.dp

// Nebula: the checkerboard that shows how see-through a colour is, under the
// picker's sample and its opacity bar.
object Checker {

    private const val CELL_DP = 6
    private const val LIGHT = 0xFFBDBDBD.toInt()
    private const val DARK = 0xFF7A7A7A.toInt()

    // A paint that fills any shape with the board.
    fun paint(context: Context): Paint {
        val cell = context.dp(CELL_DP)
        val tile = Bitmap.createBitmap(cell * 2, cell * 2, Bitmap.Config.ARGB_8888)
        Canvas(tile).apply {
            drawColor(LIGHT)
            val dark = Paint().apply { color = DARK }
            drawRect(0f, 0f, cell.toFloat(), cell.toFloat(), dark)
            drawRect(cell.toFloat(), cell.toFloat(), cell * 2f, cell * 2f, dark)
        }
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        }
    }

    // A rounded sample of a colour, the board showing through it.
    class Swatch(context: Context, private val radius: Float) : Drawable() {
        private val board = paint(context)
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val area = RectF()

        var color: Int = 0
            set(value) {
                field = value
                fill.color = value
                invalidateSelf()
            }

        override fun draw(canvas: Canvas) {
            area.set(bounds)
            canvas.drawRoundRect(area, radius, radius, board)
            canvas.drawRoundRect(area, radius, radius, fill)
        }

        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
