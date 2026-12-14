package com.supernova.launcher.ui.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.data.PaneGlass

// Nebula: the apps on a preset's small screen (PresetSampleView), in their
// own colours or on the glass the preset gives them.
internal class PresetSampleIcons(private val glass: PaneGlass?) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()

    // A row along the panel's foot; name draws the line under each.
    fun draw(canvas: Canvas, panel: RectF, dp: (Float) -> Float, name: (Float, Float, Float) -> Unit) {
        val size = dp(ICON)
        val slot = panel.width() / APPS.size
        val top = panel.bottom - dp(ICON_FOOT) - size
        paint.strokeWidth = dp(RIM_WIDTH)
        APPS.forEachIndexed { index, color ->
            val center = panel.left + slot * (index + HALF)
            box.set(center - size / 2, top, center + size / 2, top + size)
            icon(canvas, color)
            val length = size * NAME_SHARE
            name(center - length / 2, top + size + dp(NAME_GAP), length)
        }
    }

    private fun icon(canvas: Canvas, color: Int) {
        if (glass == null) {
            plate(canvas, color)
        } else {
            val veil = VEIL_CLEAR + (VEIL_FROST * glass.frostFraction).toInt()
            plate(canvas, ColorUtils.setAlphaComponent(Color.WHITE, veil))
            plate(canvas, glass.tint)
            paint.style = Paint.Style.STROKE
            plate(canvas, RIM)
            paint.style = Paint.Style.FILL
        }
        paint.color = Color.WHITE
        canvas.drawCircle(box.centerX(), box.centerY(), box.width() * GLYPH, paint)
    }

    private fun plate(canvas: Canvas, color: Int) {
        paint.color = color
        canvas.drawRoundRect(box, box.width() * ICON_RADIUS, box.width() * ICON_RADIUS, paint)
    }

    private companion object {
        const val HALF = 0.5f
        const val ICON = 15f
        const val ICON_FOOT = 11f
        const val ICON_RADIUS = 0.32f
        const val NAME_SHARE = 0.8f
        const val NAME_GAP = 4.5f
        const val GLYPH = 0.2f
        const val VEIL_CLEAR = 0x26
        const val VEIL_FROST = 0x50
        const val RIM = 0x99FFFFFF.toInt()
        const val RIM_WIDTH = 0.75f
        val APPS = intArrayOf(0xFF2EAD5B.toInt(), 0xFF2F7DE1.toInt(), 0xFFD98A1F.toInt(), 0xFFD8503F.toInt())
    }
}
