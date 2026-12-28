package com.supernova.launcher.ui.backdrop

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.hypot

// Nebula: a surface's plate with a small arrow on its top or bottom edge, to
// what it was opened from: the popup menu's (BubbleDrawable) and an open
// folder's card (FolderArrow); on a side edge for the card the Folders page's
// preview stands beside its icon. One shape: the blur, the colour, the border
// and the shadow all run through the arrow. Without one it draws as its
// parent does, and so it does with a faded border, whose edge is no line to
// stand on.
// outside: the arrow stands outside the bounds, which are all the plate's (a
// folder's card, whose parent must not clip its children); else the plate
// gives up the arrow's height of its bounds on that side (the menu's).
open class PointedDrawable(
    surface: SurfaceId,
    clearToo: Boolean = false,
    private val outside: Boolean = false
) : BackdropDrawable(surface, clearToo), Pointed {

    // The edge it stands on, pointing away from the plate.
    enum class Edge { TOP, BOTTOM, LEFT, RIGHT }

    // along: the middle of its base, in this drawable: from its left, or for
    // one on a side from its top. lean: how far to the right of that its tip
    // stands (left below 0), or down on a side, for one that points aside; 0
    // stands straight.
    data class Arrow(val edge: Edge, val along: Float, val heightPx: Float, val lean: Float = 0f) {
        val halfWidth: Float get() = halfWidth(heightPx)

        // How far out of the plate it reaches on this edge.
        fun out(on: Edge): Float = if (on == edge) heightPx else 0f

        // The arrow of a plate drawn [by] inside its edge on every side: its
        // sides stay parallel, so it is a little lower, and leans as much
        // less.
        fun inset(by: Float): Arrow {
            val lower = (heightPx - by * LOWER_PER_INSET).coerceAtLeast(0f)
            return copy(along = along - by, heightPx = lower, lean = if (heightPx > 0f) lean * lower / heightPx else 0f)
        }
    }

    override var arrow: Arrow? = null
        set(value) {
            if (field == value) return
            field = value
            invalidateSelf()
        }

    private val drawn: Arrow? get() = arrow?.takeIf { fade == null && it.heightPx > 0f }

    private val bubble = Path()
    private val edge = Path()
    private val pointer = Path()
    private val body = RectF()
    private val corners = FloatArray(RoundCorners.COUNT)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)

    // The plate and its arrow as one outline, [inset] inside their edge, for
    // a border drawn over it (SideOutlineDrawable); null without an arrow.
    fun pointedShape(inset: Float): Path? = drawn?.let { shape(it, inset, edge) }

    override fun draw(canvas: Canvas) {
        val at = drawn
        if (at == null) {
            super.draw(canvas)
            return
        }
        shape(at)
        drawShadow(canvas, bubble)
        drawBlur(canvas, bubble)
        fillInk()
        canvas.drawPath(bubble, ink)
        ink.shader = null
        if (strokePx > 0) {
            // Inside the edge, as the plain plate's: along the shape drawn
            // half the line's width in. Not a wider line clipped to the
            // shape: on Android 9 a clip stops at the bounds, which the
            // arrow stands outside of, and the line stopped at its base.
            ink.style = Paint.Style.STROKE
            ink.color = strokeColor
            ink.strokeWidth = strokePx.toFloat()
            canvas.drawPath(shape(at, strokePx / 2f, edge), ink)
        }
    }

    // The plate's colour as the plain plate has it: its wallpaper gradient
    // when one fills it (no single colour then: reading one drew nothing),
    // else the colour, either at the drawable's alpha.
    private fun fillInk() {
        ink.style = Paint.Style.FILL
        val ends = colors
        if (ends != null && ends.size > 1) {
            val (from, to) = ends(orientation)
            ink.shader = LinearGradient(from.x, from.y, to.x, to.y, ends, null, Shader.TileMode.CLAMP)
            ink.color = Color.BLACK
            ink.alpha = alpha
        } else {
            ink.shader = null
            ink.color = fill
            ink.alpha = Color.alpha(fill) * alpha / OPAQUE
        }
    }

    // Where a gradient running [way] starts and ends on the bounds.
    private fun ends(way: Orientation): Pair<PointF, PointF> {
        val box = RectF(bounds)
        return when (way) {
            Orientation.TOP_BOTTOM -> PointF(box.centerX(), box.top) to PointF(box.centerX(), box.bottom)
            Orientation.BOTTOM_TOP -> PointF(box.centerX(), box.bottom) to PointF(box.centerX(), box.top)
            Orientation.LEFT_RIGHT -> PointF(box.left, box.centerY()) to PointF(box.right, box.centerY())
            Orientation.RIGHT_LEFT -> PointF(box.right, box.centerY()) to PointF(box.left, box.centerY())
            Orientation.TL_BR -> PointF(box.left, box.top) to PointF(box.right, box.bottom)
            Orientation.BR_TL -> PointF(box.right, box.bottom) to PointF(box.left, box.top)
            Orientation.TR_BL -> PointF(box.right, box.top) to PointF(box.left, box.bottom)
            Orientation.BL_TR -> PointF(box.left, box.bottom) to PointF(box.right, box.top)
        }
    }

    // The shadow follows the arrow where an outline can be a path; before
    // Android 11 it is the plate's alone.
    override fun getOutline(outline: Outline) {
        super.getOutline(outline)
        val at = drawn ?: return
        shape(at)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            outline.setPath(bubble)
        } else if (!outside) {
            outline.setRoundRect(
                body.left.toInt(), body.top.toInt(), body.right.toInt(), body.bottom.toInt(), cornerRadius
            )
        }
    }

    private fun shape(at: Arrow) {
        shape(at, 0f, bubble)
    }

    // The plate and its arrow, [inset] inside their edge, into [into].
    private fun shape(at: Arrow, inset: Float, into: Path): Path {
        body.set(bounds)
        if (!outside) {
            body.top += at.out(Edge.TOP)
            body.bottom -= at.out(Edge.BOTTOM)
            body.left += at.out(Edge.LEFT)
            body.right -= at.out(Edge.RIGHT)
        }
        body.inset(inset, inset)
        RoundCorners.grow(radii, cornerRadius, -inset, corners)
        into.rewind()
        into.addRoundRect(body, corners, Path.Direction.CW)
        pointer(pointer, body, at.inset(inset))
        into.op(pointer, Path.Op.UNION)
        return into
    }

    companion object {
        private const val OPAQUE = 255
        // How much of the arrow its rounded tip takes.
        private const val TIP_SHARE = 0.3f
        private const val HALF_WIDTH_TO_HEIGHT = 1.15f

        // The matrix that changes x and y about.
        private val X_FOR_Y = floatArrayOf(0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)

        // How much lower an arrow is for each pixel its plate is drawn in:
        // its tip comes in by 1 / sin of half its angle, its base by 1.
        private val LOWER_PER_INSET = hypot(1f, HALF_WIDTH_TO_HEIGHT) / HALF_WIDTH_TO_HEIGHT - 1f

        fun halfWidth(heightPx: Float): Float = heightPx * HALF_WIDTH_TO_HEIGHT

        // The arrow on body's edge, into [into]: from a pixel inside the edge
        // out to the tip, rounded off. at.along is from body's corner. A
        // leaning one keeps its base and moves its tip, each shoulder the
        // same share of its side down from the tip. One on a side is drawn as
        // on the top or bottom, x and y then changed about.
        fun pointer(into: Path, body: RectF, at: Arrow) {
            val aside = at.edge == Edge.LEFT || at.edge == Edge.RIGHT
            val (edge, tip) = when (at.edge) {
                Edge.TOP -> body.top + 1 to body.top - at.heightPx
                Edge.BOTTOM -> body.bottom - 1 to body.bottom + at.heightPx
                Edge.LEFT -> body.left + 1 to body.left - at.heightPx
                Edge.RIGHT -> body.right - 1 to body.right + at.heightPx
            }
            val shoulder = tip + (edge - tip) * TIP_SHARE
            val x = (if (aside) body.top else body.left) + at.along
            val tipX = x + at.lean
            val start = x - at.halfWidth
            val end = x + at.halfWidth
            into.rewind()
            into.moveTo(start, edge)
            into.lineTo(tipX + (start - tipX) * TIP_SHARE, shoulder)
            into.quadTo(tipX, tip, tipX + (end - tipX) * TIP_SHARE, shoulder)
            into.lineTo(end, edge)
            into.close()
            if (aside) into.transform(Matrix().apply { setValues(X_FOR_Y) })
        }

        // plain's shape and colour, ready to take an arrow outside its
        // bounds: an open folder's card.
        fun from(plain: GradientDrawable, surface: SurfaceId): PointedDrawable =
            PointedDrawable(surface, outside = true).also { BackdropDrawable.copy(plain, it) }
    }
}

// A plate that can carry the arrow: a plain or blurred one (PointedDrawable)
// and a glass one (GlassPillDrawable).
interface Pointed {
    var arrow: PointedDrawable.Arrow?
}
