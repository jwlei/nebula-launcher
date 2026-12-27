package com.supernova.launcher.widget

import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withMatrix
import androidx.core.graphics.withTranslation
import androidx.core.view.children
import androidx.core.view.isVisible
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.screenRect
import kotlin.math.abs

// Nebula: whether a widget shows nothing around a point on the screen, though
// it takes a tap there. A widget drawn as one picture (KWGT) takes the taps of
// all of it, its gaps too, so what answers a tap doesn't say where it is
// empty (WidgetTaps); what it draws does.
internal object EmptySpot {

    // From the finger to the nearest thing drawn: a button's own clear edge
    // is nearer its glyph than this, and stays the button's.
    private const val REACH_DP = 24
    private const val SIDE = REACH_DP * 2

    // As good as clear, and as good as one colour: a plate's soft gradient.
    private const val CLEAR_ALPHA = 10
    private const val SAME_COLOR = 12

    // whole: the tap is most of the widget's, not a button's. Its plain
    // background is then empty too, and not just where it is see-through.
    fun at(widget: SupernovaWidgetHostView, x: Int, y: Int, whole: Boolean): Boolean =
        runLogged("look for an empty spot in a widget") { isEmpty(drawn(widget, x, y), whole) }.getOrDefault(false)

    fun isEmpty(pixels: IntArray, whole: Boolean): Boolean =
        pixels.all { it ushr ALPHA <= CLEAR_ALPHA } || whole && pixels.all { near(it, pixels[0]) }

    private fun near(one: Int, other: Int): Boolean =
        SHIFTS.all { abs((one shr it and BYTE) - (other shr it and BYTE)) <= SAME_COLOR }

    // What the widget draws round the point, a pixel a dp, without the
    // background its look has: that is the launcher's.
    private fun drawn(widget: SupernovaWidgetHostView, x: Int, y: Int): IntArray {
        val at = widget.screenRect()
        val reach = widget.context.dp(REACH_DP)
        val picture = createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(picture)
        canvas.scale(SIDE / (reach * 2f), SIDE / (reach * 2f))
        canvas.translate((at.left - x + reach).toFloat(), (at.top - y + reach).toFloat())
        drawContent(canvas, widget)
        return IntArray(SIDE * SIDE).also {
            picture.getPixels(it, 0, SIDE, 0, 0, SIDE, SIDE)
            picture.recycle()
        }
    }

    private fun drawContent(canvas: android.graphics.Canvas, widget: ViewGroup) = widget.children
        .filter { it.isVisible }
        .forEach { child ->
            canvas.withTranslation(child.left.toFloat(), child.top.toFloat()) {
                withMatrix(child.matrix) { child.draw(this) }
            }
        }

    // Where alpha, red, green and blue are in a colour.
    private const val ALPHA = 24
    private const val RED = 16
    private const val GREEN = 8
    private val SHIFTS = intArrayOf(ALPHA, RED, GREEN, 0)
    private const val BYTE = 0xFF
}
