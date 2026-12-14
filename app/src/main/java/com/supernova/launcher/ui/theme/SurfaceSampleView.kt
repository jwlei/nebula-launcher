package com.supernova.launcher.ui.theme

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.View

// Nebula: one surface on a bit of the wallpaper, in the shape it has on the
// screen, wearing a look that may be another's (StyleCopySheet).
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
internal class SurfaceSampleView(
    context: Context,
    private val surface: SurfaceId,
    resolved: ResolvedSurface,
    blur: Int
) : View(context) {

    // How a surface sits in the sample: its share of the width and height,
    // from the left and the top.
    private enum class Place(val left: Float, val top: Float, val right: Float, val bottom: Float, val radius: Float) {
        BAR(left = 0.08f, top = 0.33f, right = 0.92f, bottom = 0.67f, radius = 16f),
        DOCK(left = 0.05f, top = 0.44f, right = 0.95f, bottom = 0.94f, radius = 12f),
        PAGE(left = 0f, top = 0.12f, right = 1f, bottom = 1.2f, radius = 14f),
        WINDOW(left = 0.18f, top = 0.12f, right = 0.82f, bottom = 0.88f, radius = 12f),
        COLUMN(left = 0.78f, top = 0.08f, right = 0.94f, bottom = 0.92f, radius = 10f)
    }

    private val place = when (surface) {
        SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR -> Place.BAR
        SurfaceId.DOCK -> Place.DOCK
        SurfaceId.DRAWER, SurfaceId.INDEX, SurfaceId.LIST_PANEL -> Place.PAGE
        SurfaceId.LETTERS -> Place.COLUMN
        else -> Place.WINDOW
    }
    private val painter = SamplePainter(this)
    private val plate = SamplePainter.Plate(resolved, blur, place.radius)
    private val icons = PresetSampleIcons(glass = null)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) =
        plate.area.set(w * place.left, h * place.top, w * place.right, h * place.bottom)

    override fun onDraw(canvas: Canvas) = painter.screen(canvas, blur = 0) {
        painter.plate(this, plate)
        when (place) {
            Place.BAR -> {
                painter.field(this, plate)
                // Where it has a button, in the accent.
                val end = plate.area.right - plate.area.height() / 2
                painter.dot(this, end, plate.area.centerY(), BUTTON, plate.resolved.accent)
            }
            Place.DOCK -> apps(this)
            Place.PAGE -> painter.rows(this, plate, PAGE_ROWS)
            Place.WINDOW -> if (surface == SurfaceId.FOLDER) apps(this) else painter.rows(this, plate)
            Place.COLUMN -> letters(this)
        }
    }

    private fun apps(canvas: Canvas) = icons.draw(canvas, plate.area, painter::dp) { left, y, length ->
        painter.line(canvas, left, y, length, plate.resolved.text)
    }

    private fun letters(canvas: Canvas) {
        val area = plate.area
        val step = area.height() / (LETTERS + 1)
        repeat(LETTERS) { at ->
            val color = if (at == 1) plate.resolved.accent else plate.resolved.text
            painter.dot(canvas, area.centerX(), area.top + step * (at + 1), LETTER, color)
        }
    }

    private companion object {
        const val BUTTON = 4f
        const val PAGE_ROWS = 4
        const val LETTERS = 7
        const val LETTER = 2f
    }
}
