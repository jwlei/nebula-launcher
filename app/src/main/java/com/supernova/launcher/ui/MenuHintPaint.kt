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
    private val eraser = RowFade()
    private val arrow = HintArrow(unit).apply { color = wear.text }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)

    // How far in a dissolving edge reaches, but never most of a low menu.
    private val dissolved: Float get() = minOf(wear.dissolvePx, menu.height / LEAST_SHARE)

    // From the menu's edge to where the hint starts. A look at the edges
    // keeps off a dissolving one.
    private fun start(look: MenuHintLook): Float = menu.rimPx + if (look.takesDp > 0) dissolved else 0f

    // What the hint takes at an edge with plenty past it.
    private fun most(look: MenuHintLook, up: Boolean): MenuHintMath.Edge {
        val takes = look.takesDp * unit
        val from = start(look)
        return when {
            look.fades && look.arrow -> {
                val reach = if (wear.plate != null) PLATE_DP / 2 else HintArrow.REACH_DP
                MenuHintMath.Edge(from + MenuHintMath.ground(arrowAt(look, up), reach, ARROW_GAP_DP) * unit, takes)
            }
            look.fades -> MenuHintMath.Edge(from, takes)
            // With a dissolving edge the rows go as the slab does: a card in
            // them ran on past it to a hard end.
            look == MenuHintLook.SCROLLBAR -> MenuHintMath.Edge(from, 2 * dissolved)
            else -> MenuHintMath.Edge(from + takes, 0f)
        }
    }

    // How far in from an edge the hint reaches at most.
    fun reach(look: MenuHintLook): Float =
        maxOf(most(look, up = true).run { cut + fade }, most(look, up = false).run { cut + fade })

    private fun edge(look: MenuHintLook, hidden: Int, up: Boolean): MenuHintMath.Edge =
        most(look, up).run { MenuHintMath.edge(hidden, cut, fade) }

    // Whether no row shows there, so far down the menu.
    fun cuts(look: MenuHintLook, hidden: MenuHintMath.Hidden, y: Float): Boolean =
        y < edge(look, hidden.above, up = true).cut || y > menu.height - edge(look, hidden.below, up = false).cut

    // draw: the rows. The canvas is scrolled already: the menu's top is at
    // its scrollY.
    fun rows(canvas: Canvas, look: MenuHintLook, hidden: MenuHintMath.Hidden, draw: () -> Unit) {
        val top = edge(look, hidden.above, up = true)
        val bottom = edge(look, hidden.below, up = false)
        val from = menu.scrollY + top.cut
        val to = menu.scrollY + menu.height - bottom.cut
        val width = menu.width.toFloat()
        canvas.withClip(0f, from, width, to) {
            val fades = top.fade >= 1f || bottom.fade >= 1f
            if (fades) saveLayer(0f, from, width, to, null)
            draw()
            if (top.fade >= 1f) eraser.erase(this, width, from, top.fade)
            if (bottom.fade >= 1f) eraser.erase(this, width, to, -bottom.fade)
            if (fades) restore()
        }
    }

    fun arrows(canvas: Canvas, look: MenuHintLook, hidden: MenuHintMath.Hidden) {
        arrow(canvas, look, hidden.above, up = true)
        arrow(canvas, look, hidden.below, up = false)
    }

    private fun arrow(canvas: Canvas, look: MenuHintLook, hidden: Int, up: Boolean) {
        val inwards = start(look) + arrowAt(look, up) * unit
        val least = ARROW_GONE_DP * unit
        // Over rows that fade it is gone before they come out under it.
        val gone = if (look.fades) {
            most(look, up).run { MenuHintMath.hiddenFor(inwards + HintArrow.REACH_DP * unit, cut, fade) }
        } else {
            least
        }
        val shade = MenuHintMath.shade(hidden, gone, over = least)
        if (shade <= 0f) return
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

    // Its middle, in dp from where the hint starts.
    private fun arrowAt(look: MenuHintLook, up: Boolean): Float {
        if (!look.fades || wear.plate != null) return STRIP_ARROW_DP
        // Further in with the menu's own arrow right outside it.
        val beside = menu.pointer?.let { (onTop, x) ->
            onTop == up && abs(x - menu.width / 2f) < POINTER_NEAR_DP * unit
        } == true
        return if (beside) EDGE_ARROW_DP + POINTER_GAP_DP else EDGE_ARROW_DP
    }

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

        // From where the hint starts to the arrow's middle: before rows that
        // fade, and in the strip or on its plate.
        const val EDGE_ARROW_DP = 8f
        const val STRIP_ARROW_DP = 10f
        const val PLATE_DP = 18f

        // From it, or its plate, to where rows that fade begin to show.
        const val ARROW_GAP_DP = 3f

        // The strip's arrow is gone with this much left: the menu's own
        // padding. Any arrow comes in over as much.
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
