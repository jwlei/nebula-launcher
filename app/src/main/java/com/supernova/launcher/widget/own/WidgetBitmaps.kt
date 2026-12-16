package com.supernova.launcher.widget.own

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import java.io.File

// Nebula: the pictures the widgets hand their host: a widget's views can't
// clip, crop or draw, so album art, a photo, the battery's ring and its bar
// are drawn here, at the size the widget shows them.
internal object WidgetBitmaps {

    // src cropped to fill width x height, corners rounded, dimmed by `scrim`
    // (a colour laid over it; 0 for none).
    fun filled(src: Bitmap, width: Int, height: Int, radius: Float, scrim: Int = 0): Bitmap {
        val out = createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1))
        val canvas = Canvas(out)
        val box = RectF(0f, 0f, out.width.toFloat(), out.height.toFloat())
        canvas.clipPath(Path().apply { addRoundRect(box, radius, radius, Path.Direction.CW) })
        // The middle of src, in the box's proportions.
        val scale = maxOf(box.width() / src.width, box.height() / src.height)
        val cropW = (box.width() / scale).toInt().coerceIn(1, src.width)
        val cropH = (box.height() / scale).toInt().coerceIn(1, src.height)
        val left = (src.width - cropW) / 2
        val top = (src.height - cropH) / 2
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, Rect(left, top, left + cropW, top + cropH), box, paint)
        if (scrim != 0) canvas.drawColor(scrim)
        return out
    }

    // A picture file, read no larger than it will be shown.
    fun read(file: File, width: Int, height: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= width && bounds.outHeight / (sample * 2) >= height) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    // A level's colour, and the colour of the part it hasn't filled.
    class Ink(val level: Int, val track: Int)

    // The battery as a ring: a faint full circle, and over it the level,
    // from the top, clockwise.
    fun ring(size: Int, level: Int, ink: Ink): Bitmap {
        val out = createBitmap(size, size)
        val stroke = size * RING_STROKE
        val box = RectF(stroke / 2, stroke / 2, size - stroke / 2, size - stroke / 2)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        val canvas = Canvas(out)
        canvas.drawArc(box, 0f, FULL_TURN, false, paint.apply { color = ink.track })
        if (level > 0) {
            canvas.drawArc(box, TOP, FULL_TURN * level / PERCENT, false, paint.apply { color = ink.level })
        }
        return out
    }

    // The battery as a bar, filled from the start side.
    fun bar(width: Int, height: Int, level: Int, ink: Ink, fromRight: Boolean): Bitmap {
        val out = createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1))
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = out.height / 2f
        val full = RectF(0f, 0f, out.width.toFloat(), out.height.toFloat())
        canvas.drawRoundRect(full, radius, radius, paint.apply { color = ink.track })
        // Never shorter than its own round ends.
        val shortest = full.height().coerceAtMost(full.width())
        val filled = (full.width() * level / PERCENT).coerceIn(shortest, full.width())
        if (level > 0) {
            val left = if (fromRight) full.right - filled else 0f
            val part = RectF(left, 0f, left + filled, full.bottom)
            canvas.drawRoundRect(part, radius, radius, paint.apply { color = ink.level })
        }
        return out
    }

    // `color` at that much of its own opacity.
    fun faded(color: Int, alpha: Float): Int =
        Color.argb((Color.alpha(color) * alpha).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    private const val RING_STROKE = 0.09f
    private const val FULL_TURN = 360f
    private const val TOP = -90f
    private const val PERCENT = 100f
}
