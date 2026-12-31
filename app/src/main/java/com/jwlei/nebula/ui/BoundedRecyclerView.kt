package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.withClip

// RecyclerView with a runtime height cap: content-sized until the cap, then it
// scrolls. RecyclerView has no maxHeight of its own, and sizing a grid from an
// estimated row height left an empty band under short grids. The folder popup
// and the floating search window both size a card this way.
// Nebula: its rows can fade out at its edges as the drawer's do
// (EdgeFadeRecyclerView), which the full-screen search window has.
open class BoundedRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : EdgeFadeRecyclerView(context, attrs) {

    // NO_CAP = no cap. Zero is a real cap: a card with no room gets no list.
    var maxHeight: Int = NO_CAP
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // Nebula: an open folder's Arrow strip hint (FolderHint): no row shows
    // this near an end with more past it, in px. No more than is hidden
    // there, so it is gone as the end is reached and no row jumps.
    var strip: Int = 0
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    // Nebula: the soft edge of a folder that moves sideways, in px: its apps
    // fade out at a side with more past it, as fadeTop and fadeBottom do up
    // and down. The apps are then cut at the list's own sides, where they
    // otherwise show as far as the card's.
    var fadeSides: Int = 0
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    private val sideGradient =
        LinearGradient(0f, 0f, 1f, 0f, Color.BLACK, Color.TRANSPARENT, Shader.TileMode.CLAMP)
    private val sideMatrix = Matrix()
    private val sidePaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }

    override fun draw(canvas: Canvas) {
        val hidden = if (strip > 0 || fadeSides > 0) FolderScrollHint.hidden(this) else null
        if (hidden == null || !hidden.any) {
            super.draw(canvas)
            return
        }
        val vertical = layoutManager?.canScrollVertically() == true
        val before = minOf(strip, hidden.above).toFloat()
        val after = minOf(strip, hidden.below).toFloat()
        when {
            strip > 0 && vertical -> canvas.withClip(0f, before, width.toFloat(), height - after) { super.draw(canvas) }
            strip > 0 -> canvas.withClip(before, 0f, width - after, height.toFloat()) { super.draw(canvas) }
            vertical -> super.draw(canvas)
            else -> drawFadedSides(canvas, hidden)
        }
    }

    private fun drawFadedSides(canvas: Canvas, hidden: MenuHintMath.Hidden) {
        val w = width.toFloat()
        val h = height.toFloat()
        val layer = canvas.saveLayer(0f, 0f, w, h, null)
        super.draw(canvas)
        eraseSide(canvas, 0f, fadeSides * strength(hidden.above, fadeSides), h)
        eraseSide(canvas, w, -fadeSides * strength(hidden.below, fadeSides), h)
        canvas.restoreToCount(layer)
    }

    // length: in from the side at x, to the left of it below 0.
    private fun eraseSide(canvas: Canvas, x: Float, length: Float, height: Float) {
        if (length > -1f && length < 1f) return
        sideMatrix.setScale(length, 1f)
        sideMatrix.postTranslate(x, 0f)
        sideGradient.setLocalMatrix(sideMatrix)
        // Set again after each matrix: the paint picks its new state up here.
        sidePaint.shader = sideGradient
        canvas.drawRect(minOf(x, x + length), 0f, maxOf(x, x + length), height, sidePaint)
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        var spec = heightSpec
        val mode = View.MeasureSpec.getMode(heightSpec)
        // An exact height (the horizontal paging viewport) is never capped.
        if (maxHeight >= 0 && mode != View.MeasureSpec.EXACTLY) {
            val size = View.MeasureSpec.getSize(heightSpec)
            val capped = if (mode == View.MeasureSpec.UNSPECIFIED) maxHeight else minOf(size, maxHeight)
            spec = View.MeasureSpec.makeMeasureSpec(capped, View.MeasureSpec.AT_MOST)
        }
        super.onMeasure(widthSpec, spec)
    }

    companion object {
        const val NO_CAP = -1
    }
}
