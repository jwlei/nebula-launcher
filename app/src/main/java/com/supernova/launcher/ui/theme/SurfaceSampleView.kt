package com.supernova.launcher.ui.theme

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.View

// Nebula: one surface on a bit of the wallpaper, in the shape it has on the
// screen (SurfaceSamplePlace) and with what it holds there in words
// (SurfaceSampleContents), wearing a look that may be another's (Same look
// as, StyleCopySheet).
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
internal class SurfaceSampleView(
    context: Context,
    private val surface: SurfaceId,
    resolved: ResolvedSurface,
    blur: Int
) : View(context) {

    private val place = SurfaceSamplePlace.of(surface)
    private val painter = SamplePainter(this)
    private val plate = SamplePainter.Plate(resolved, blur, place.radius)
    private val contents = SurfaceSampleContents(this, painter, plate)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val area = place.area(w.toFloat(), h.toFloat())
        plate.area.set(area.left, area.top, area.right, area.bottom)
        contents.sized()
    }

    override fun onDraw(canvas: Canvas) = painter.screen(canvas, blur = 0) {
        painter.plate(this, plate)
        contents.draw(this, surface, place)
    }
}
