package com.jwlei.nebula.ui.settings.preview

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.MaterialColors
import com.jwlei.nebula.ui.settings.Measure

// Nebula: the mark a preview draws over itself while a spacing bar moves: the
// stretch of the screen the bar sets as a band in the accent colour, with the
// bar's number on a plate by it, as a design tool shows a measurement. No
// words, so it reads the same in every language. Where the preview's own
// picture has the stretch the band lies on the picture (MeasureScene.Picture);
// where it has not, the end of the home screen that has it is drawn in outline
// over the picture for as long as the mark shows (MeasureOutline). Everything
// is worked out in place(), so drawing makes nothing new.
internal class MeasureMark(private val host: View) {

    private val density = host.resources.displayMetrics.density

    // The measure it shows; null while it shows none.
    var measure: Measure? = null
        private set
    private var value = ""

    private val fade = MarkFade(host) { measure = null }
    private val outline = MeasureOutline(density)

    private var accent = Color.WHITE
    private var onAccent = Color.BLACK
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = maxOf(1f, density) }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, TEXT_SP, host.resources.displayMetrics)
    }

    // What place() worked out: the bands and the number's plate.
    private val bands = Array(2) { RectF() }
    private var bandCount = 0
    private val plate = RectF()
    private var textX = 0f
    private var textBase = 0f

    // At once, and for as long as nothing lets it go.
    fun show(measure: Measure, value: String) {
        if (this.measure == null) {
            accent = MaterialColors.getColor(host, androidx.appcompat.R.attr.colorAccent, Color.WHITE)
            onAccent = if (ColorUtils.calculateLuminance(accent) > HALF) Color.BLACK else Color.WHITE
        }
        this.measure = measure
        this.value = value
        fade.show()
    }

    // Let go: it stays a moment, then fades over ms (0: goes at once).
    fun fade(ms: Long) {
        if (measure != null) fade.leave(ms)
    }

    // Gone at once: its preview has left the screen.
    fun drop() = fade.drop()

    // scene: where its stretch is in a host so big; null where the screen as
    // set has none, and nothing is drawn. rtl: the number goes by the band at
    // the start.
    fun place(scene: MeasureScene?, rtl: Boolean) {
        val width = host.width
        val height = host.height
        bandCount = 0
        outline.clear()
        if (width <= 0 || height <= 0) return
        when (scene) {
            null -> Unit
            is MeasureScene.Picture -> scene.bands.take(bands.size).forEach(::band)
            is MeasureScene.Foot -> band(outline.foot(scene.foot, width, height).band(scene.stretch, width))
            is MeasureScene.Head -> band(outline.head(scene.head, width, height, rtl).band(scene.stretch, width))
        }
        placePlate(width, height, rtl)
        host.invalidate()
    }

    private fun band(band: Band) {
        bands[bandCount++].set(band.left, band.top, band.right, band.bottom)
    }

    // Two bands are the sides': the number stands by the one at the start, at
    // its foot. One runs across: the number is in it, or over or under it.
    private fun placePlate(width: Int, height: Int, rtl: Boolean) {
        if (bandCount == 0) return
        val gap = PLATE_GAP_DP * density
        val wide = ink.measureText(value) + 2 * PLATE_PAD_H_DP * density
        val tall = ink.descent() - ink.ascent() + 2 * PLATE_PAD_V_DP * density
        val left: Float
        val top: Float
        if (bandCount == 2) {
            left = if (rtl) bands[1].left - gap - wide else bands[0].right + gap
            top = bands[0].bottom - gap - tall
        } else {
            val across = bands[0]
            left = (width - wide) / 2
            top = BandPlace.plateTop(Band(across.left, across.top, across.right, across.bottom), tall, gap)
        }
        val x = left.coerceIn(0f, maxOf(0f, width - wide))
        val y = top.coerceIn(0f, maxOf(0f, height - tall))
        plate.set(x, y, x + wide, y + tall)
        textX = plate.centerX()
        textBase = plate.top + PLATE_PAD_V_DP * density - ink.ascent()
    }

    // A band of no height or width draws as its edge alone: a line.
    fun draw(canvas: Canvas) {
        val shown = fade.shown
        if (shown <= 0f || bandCount == 0) return
        outline.draw(canvas, shown)
        paint.color = accent
        for (at in 0 until bandCount) {
            val band = bands[at]
            paint.style = Paint.Style.FILL
            paint.alpha = (BAND_ALPHA * shown).toInt()
            if (band.width() > 0f && band.height() > 0f) canvas.drawRect(band, paint)
            paint.style = Paint.Style.STROKE
            paint.alpha = (OPAQUE * shown).toInt()
            canvas.drawRect(band, paint)
        }
        paint.style = Paint.Style.FILL
        val round = plate.height() / 2
        canvas.drawRoundRect(plate, round, round, paint)
        ink.color = onAccent
        ink.alpha = (OPAQUE * shown).toInt()
        canvas.drawText(value, textX, textBase, ink)
    }

    private companion object {
        const val TEXT_SP = 12f
        const val PLATE_PAD_H_DP = 7f
        const val PLATE_PAD_V_DP = 2f
        const val PLATE_GAP_DP = 4f
        const val OPAQUE = 255
        const val BAND_ALPHA = 0x66
        const val HALF = 0.5
    }
}
