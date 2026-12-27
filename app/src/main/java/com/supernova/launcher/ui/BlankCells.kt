package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.graphics.withClip
import com.supernova.launcher.R
import com.supernova.launcher.data.BlankIcon
import kotlin.math.ceil

// Nebula: the checkerboard of a transparent icon (BlankIcon.Marks) over all
// the cells of one larger than a cell (#19): the mark in its icon's place
// said where the icon is, not how far the item reaches, and a drop beside it
// was pushed aside by cells that looked empty. Drawn by its tile
// (IconTileLayout), under the icon and label, in the greys of ic_checkerboard.
internal class BlankCells(private val tile: View) {

    private val light = Paint().apply {
        color = LIGHT
        alpha = BlankIcon.FAINT
    }
    private val dark = Paint().apply {
        color = DARK
        alpha = BlankIcon.FAINT
    }
    private val edge = Path()
    private val round = tile.resources.getDimension(R.dimen.widget_corner_radius)

    // squarePx: a square's side, a quarter of the icon's, as in its own mark.
    fun draw(canvas: Canvas, squarePx: Float) {
        val width = tile.width.toFloat()
        val height = tile.height.toFloat()
        if (squarePx <= 0f || width <= 0f || height <= 0f) return
        edge.rewind()
        edge.addRoundRect(0f, 0f, width, height, round, round, Path.Direction.CW)
        canvas.withClip(edge) {
            drawRect(0f, 0f, width, height, light)
            for (row in 0 until ceil(height / squarePx).toInt()) {
                for (column in row % 2 until ceil(width / squarePx).toInt() step 2) {
                    val left = column * squarePx
                    val top = row * squarePx
                    drawRect(left, top, left + squarePx, top + squarePx, dark)
                }
            }
        }
    }

    companion object {
        const val SQUARES_ACROSS = 4f
        private const val LIGHT = 0xFFE6E6E6.toInt()
        private const val DARK = 0xFF9A9A9A.toInt()
    }
}
