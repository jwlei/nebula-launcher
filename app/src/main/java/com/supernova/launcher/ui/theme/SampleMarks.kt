package com.supernova.launcher.ui.theme

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

// Nebula: the words and small marks on a picture of one surface
// (SurfaceSampleView): real words in place of lines, so a tile reads as the
// part it shows. Sizes are in dp, not sp: the picture is one size whatever
// the font scale.
internal class SampleMarks(private val view: View) {

    // A word's colour and its height in dp.
    class Ink(val color: Int, val sizeDp: Float)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density: Float get() = view.resources.displayMetrics.density

    // A word from left, its middle at y.
    fun word(canvas: Canvas, word: String, left: Float, y: Float, ink: Ink) {
        set(ink, Paint.Align.LEFT)
        canvas.drawText(word, left, baseline(y), paint)
    }

    // A word with its middle at x and y.
    fun centred(canvas: Canvas, word: String, x: Float, y: Float, ink: Ink) {
        set(ink, Paint.Align.CENTER)
        canvas.drawText(word, x, baseline(y), paint)
    }

    fun width(word: String, ink: Ink): Float {
        set(ink, Paint.Align.LEFT)
        return paint.measureText(word)
    }

    // A search field's magnifier, its glass centred at x and y.
    fun lens(canvas: Canvas, x: Float, y: Float, color: Int) {
        val glass = LENS_DP * density
        paint.color = color
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = LENS_LINE_DP * density
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawCircle(x, y, glass, paint)
        val from = glass * DIAGONAL
        val to = from + glass * HANDLE
        canvas.drawLine(x + from, y + from, x + to, y + to, paint)
        paint.style = Paint.Style.FILL
    }

    // A rounded plate under a word: a search field, a chosen tab, a letter's
    // tile. Never rounder than a pill.
    fun chip(canvas: Canvas, area: RectF, radiusDp: Float, color: Int) {
        val radius = minOf(radiusDp * density, area.height() / 2)
        paint.color = color
        canvas.drawRoundRect(area, radius, radius, paint)
    }

    private fun set(ink: Ink, align: Paint.Align) {
        paint.style = Paint.Style.FILL
        paint.color = ink.color
        paint.textSize = ink.sizeDp * density
        paint.textAlign = align
    }

    // Where the text's baseline is for its middle to be at y.
    private fun baseline(y: Float): Float = y - (paint.ascent() + paint.descent()) / 2

    private companion object {
        const val LENS_DP = 3.2f
        const val LENS_LINE_DP = 1.4f
        // From the glass's middle to its rim, down and to the right.
        const val DIAGONAL = 0.7071f
        const val HANDLE = 0.75f
    }
}
