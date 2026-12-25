package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.view.View
import androidx.core.graphics.withClip
import com.supernova.launcher.ui.theme.ContrastRatio
import com.supernova.launcher.ui.theme.ResolvedSurface
import kotlin.math.abs

// Nebula: draws the long-press menu's scroll hint (MenuHintLook) for its
// scroller. The rows themselves are faded or cut: the menu may be
// see-through, so there is no colour to lay over them.
internal class MenuHintPaint(private val menu: MenuScroller, private val wear: Wear) {

    // plate: under the arrow in a menu of pills, which has no slab there;
    // null for none. cornerPx: the slab's. dissolvePx: how far in from its
    // edges a faded border leaves too little of the slab to draw on.
    class Wear(val text: Int, val plate: Int?, val cornerPx: Float, val dissolvePx: Float) {
        companion object {
            fun of(surface: ResolvedSurface, style: PopupMenuStyle, density: Float): Wear =
                if (style == PopupMenuStyle.PILLS) {
                    Wear(surface.text, plate = surface.surface, cornerPx = 0f, dissolvePx = 0f)
                } else {
                    val dissolved = MenuBubble.dissolvePx(surface.outline, density)
                    Wear(surface.text, plate = null, MenuBubble.cornerPx(style, density), dissolved)
                }
        }
    }

    private val unit = menu.resources.displayMetrics.density
    private val fade = RowFade()
    private val arrow = HintArrow(unit).apply { color = wear.text }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)

    // From the menu's edge to where the hint starts. A look at the edges
    // keeps off a dissolving one, but never takes most of a low menu.
    private fun start(look: MenuHintLook): Float =
        menu.rimPx + if (look.takesDp > 0) minOf(wear.dissolvePx, menu.height / LEAST_SHARE) else 0f

    // How far in from an edge the hint reaches at most.
    fun reach(look: MenuHintLook): Float = start(look) + look.takesDp * unit

    private fun edge(look: MenuHintLook, hidden: Int): MenuHintMath.Edge =
        if (look.fades) {
            MenuHintMath.edge(hidden, cut = start(look), fade = look.takesDp * unit)
        } else {
            MenuHintMath.edge(hidden, cut = reach(look), fade = 0f)
        }

    // Whether no row shows there, so far down the menu.
    fun cuts(look: MenuHintLook, hidden: MenuHintMath.Hidden, y: Float): Boolean =
        y < edge(look, hidden.above).cut || y > menu.height - edge(look, hidden.below).cut

    // draw: the rows. The canvas is scrolled already: the menu's top is at
    // its scrollY.
    fun rows(canvas: Canvas, look: MenuHintLook, hidden: MenuHintMath.Hidden, draw: () -> Unit) {
        val top = edge(look, hidden.above)
        val bottom = edge(look, hidden.below)
        val from = menu.scrollY + top.cut
        val to = menu.scrollY + menu.height - bottom.cut
        val width = menu.width.toFloat()
        canvas.withClip(0f, from, width, to) {
            val fades = top.fade >= 1f || bottom.fade >= 1f
            if (fades) saveLayer(0f, from, width, to, null)
            draw()
            if (top.fade >= 1f) fade.erase(this, width, from, top.fade)
            if (bottom.fade >= 1f) fade.erase(this, width, to, -bottom.fade)
            if (fades) restore()
        }
    }

    fun arrows(canvas: Canvas, look: MenuHintLook, hidden: MenuHintMath.Hidden) {
        arrow(canvas, look, hidden.above, up = true)
        arrow(canvas, look, hidden.below, up = false)
    }

    private fun arrow(canvas: Canvas, look: MenuHintLook, hidden: Int, up: Boolean) {
        val shade = MenuHintMath.shade(hidden, ARROW_GONE_DP * unit)
        if (shade <= 0f) return
        val at = when {
            !look.fades || wear.plate != null -> STRIP_ARROW_DP
            besidePointer(up) -> EDGE_ARROW_DP + POINTER_GAP_DP
            else -> EDGE_ARROW_DP
        }
        val inwards = start(look) + at * unit
        val x = menu.width / 2f
        val y = if (up) menu.scrollY + inwards else menu.scrollY + menu.height - inwards
        wear.plate?.let {
            // In the pills' colour, made solid: there is only wallpaper behind it.
            ink.color = ContrastRatio.readable(it or OPAQUE, on = wear.text)
            ink.alpha = (Color.alpha(ink.color) * shade).toInt()
            canvas.drawCircle(x, y, PLATE_DP * unit / 2, ink)
        }
        arrow.draw(canvas, x, y, if (up) HintArrow.UP else HintArrow.DOWN, shade)
    }

    // Whether the menu's own arrow stands right outside the hint's.
    private fun besidePointer(up: Boolean): Boolean =
        menu.pointer?.let { (onTop, x) -> onTop == up && abs(x - menu.width / 2f) < POINTER_NEAR_DP * unit } == true

    // shade: how much of the bar is in sight, 0 to 1.
    fun bar(canvas: Canvas, hidden: MenuHintMath.Hidden, shade: Float) {
        if (shade <= 0f) return
        val edge = menu.rimPx + wear.dissolvePx
        val side = edge + BAR_EDGE_DP * unit
        // This near the side, half the corner's radius is clear of its curve.
        val end = edge + maxOf(BAR_EDGE_DP * unit, wear.cornerPx / 2)
        val thumb = MenuHintMath.thumb(menu.height - 2 * end, menu.height, hidden, BAR_SHORTEST_DP * unit)
        val thick = BAR_DP * unit
        val left = if (menu.layoutDirection == View.LAYOUT_DIRECTION_RTL) side else menu.width - side - thick
        val top = menu.scrollY + end + thumb.top
        ink.color = wear.text
        ink.alpha = (BAR_ALPHA * shade).toInt()
        canvas.drawRoundRect(left, top, left + thick, top + thumb.length, thick / 2, thick / 2, ink)
    }

    private companion object {
        const val OPAQUE = 0xFF shl 24

        // From where the hint starts to the arrow's middle: in the fade, and
        // in the strip or on its plate.
        const val EDGE_ARROW_DP = 8f
        const val STRIP_ARROW_DP = 10f
        const val PLATE_DP = 18f

        // The arrow is gone with this much left: the menu's own padding.
        const val ARROW_GONE_DP = 10f

        // How near the menu's own arrow counts as beside it, and the room then.
        const val POINTER_NEAR_DP = 16f
        const val POINTER_GAP_DP = 4f
        const val BAR_DP = 3f
        const val BAR_EDGE_DP = 4f
        const val BAR_SHORTEST_DP = 24f
        const val BAR_ALPHA = 0x66
        const val LEAST_SHARE = 8f
    }
}

// Rubs out the rows towards an edge: all of them at it, none a length away.
private class RowFade {

    private val gradient = LinearGradient(0f, 0f, 0f, 1f, Color.BLACK, Color.TRANSPARENT, Shader.TileMode.CLAMP)
    private val matrix = Matrix()
    private val paint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }

    // length: down from the edge, or up from it below 0.
    fun erase(canvas: Canvas, width: Float, edge: Float, length: Float) {
        matrix.setScale(1f, length)
        matrix.postTranslate(0f, edge)
        gradient.setLocalMatrix(matrix)
        // Set again after each matrix: the paint picks its new state up here.
        paint.shader = gradient
        canvas.drawRect(0f, minOf(edge, edge + length), width, maxOf(edge, edge + length), paint)
    }
}
