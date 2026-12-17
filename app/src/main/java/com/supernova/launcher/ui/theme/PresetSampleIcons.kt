package com.supernova.launcher.ui.theme

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.data.PaneGlass

// Nebula: the apps on a small picture of the launcher (PresetSampleView,
// SurfaceSampleView), in their own colours or on the glass the look gives
// them.
internal class PresetSampleIcons(private val glass: PaneGlass?) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private val spot = RectF()

    // A row along the panel's foot; name draws the line under each.
    fun draw(canvas: Canvas, panel: RectF, dp: (Float) -> Float, name: (Float, Float, Float) -> Unit) {
        val size = dp(ICON)
        val slot = panel.width() / ROW
        val top = panel.bottom - dp(ICON_FOOT) - size
        repeat(ROW) { index ->
            val center = panel.left + slot * (index + HALF)
            spot.set(center - size / 2, top, center + size / 2, top + size)
            icon(canvas, spot, index)
            val length = size * NAME_SHARE
            name(center - length / 2, top + size + dp(NAME_GAP), length)
        }
    }

    // One app filling at, the index-th of the sample's apps (their colours
    // go round).
    fun icon(canvas: Canvas, at: RectF, index: Int) {
        box.set(at)
        paint.strokeWidth = box.width() * RIM_SHARE
        val color = APPS[index % APPS.size]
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
        // The rim's width, of the icon's.
        const val RIM_SHARE = 0.05f
        const val ROW = 4
        val APPS = intArrayOf(
            0xFF2EAD5B.toInt(), 0xFF2F7DE1.toInt(), 0xFFD98A1F.toInt(), 0xFFD8503F.toInt(),
            0xFF8E5BD9.toInt(), 0xFF1FA3A3.toInt(), 0xFFD94F8C.toInt(), 0xFF5F6B7A.toInt()
        )
    }
}
