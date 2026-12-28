package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import androidx.core.graphics.withClip
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.ui.backdrop.drawFaded
import com.supernova.launcher.ui.backdrop.fadesItself

// The dock's bar. Its background (or blur) fills its bounds; the inset and
// behind-nav options move and size the bar itself. While its pages move
// (DockSlide), its slots are held inside that background, so an icon slides
// in and out at the background's edge (#606). A dock at rest isn't clipped:
// a badge, a label or a large icon that pokes out of it still does.
open class DockBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    // The background's corner radii in px, [TL, TR, BR, BL]; zeros for a
    // square background or none.
    var corners: FloatArray = FloatArray(CORNERS)
        set(value) {
            if (field.contentEquals(value)) return
            field = value.copyOf()
            shape = null
            if (clipping) invalidate()
        }

    // Whether the slots are held inside the background: on while a page turn
    // or a drag moves them.
    var clipping = false
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    // Nebula: the children's places in the order they are drawn, bottom first,
    // by their tag_dock_layer (DockGridLayout); the touch goes the other way
    // through it. Worked out anew once they change.
    private var drawn: IntArray? = null
    private val order: IntArray
        get() = drawn?.takeIf { it.size == childCount }
            ?: children.toList().withIndex().sortedBy { it.value.getTag(R.id.tag_dock_layer) as? Int ?: 0 }
                .map { it.index }.toIntArray().also { drawn = it }

    init {
        isChildrenDrawingOrderEnabled = true
        setOnHierarchyChangeListener(object : OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View?, child: View?) {
                drawn = null
            }

            override fun onChildViewRemoved(parent: View?, child: View?) {
                drawn = null
            }
        })
    }

    override fun getChildDrawingOrder(childCount: Int, drawingPosition: Int): Int =
        order.getOrElse(drawingPosition) { drawingPosition }

    fun inDrawnOrder(): List<View> = order.map(::getChildAt)

    private var shape: Path? = null

    // The background's shape in the bar's coordinates. A moving page only
    // crosses its sides, so above and below it, where its edge runs straight,
    // it stays open: what pokes out of the dock at rest pokes out moving too.
    fun slideClip(): Path = shape ?: buildShape().also { shape = it }

    private fun buildShape(): Path {
        val w = width.toFloat()
        val h = height.toFloat()
        // Nebula: as the background is drawn (DockShape.fitted). Each held to
        // half the height, a round top over a square bottom was cut squarer
        // than it is drawn, and an icon slid out past its corner.
        val r = DockShape.fitted(corners, w, h)
        val tl = r.first()
        val tr = r[1]
        val br = r[2]
        val bl = r.last()
        val radii = floatArrayOf(tl, tl, tr, tr, br, br, bl, bl)
        val path = Path().apply { addRoundRect(0f, 0f, w, h, radii, Path.Direction.CW) }
        val reach = maxOf(w, h)
        if (w - tr > tl) {
            path.op(Path().apply { addRect(tl, -reach, w - tr, h / 2f, Path.Direction.CW) }, Path.Op.UNION)
        }
        if (w - br > bl) {
            path.op(Path().apply { addRect(bl, h / 2f, w - br, h + reach, Path.Direction.CW) }, Path.Op.UNION)
        }
        return path
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        shape = null
    }

    // Nebula: faded, it keeps its shadow (ShadowFade).
    override fun onSetAlpha(alpha: Int): Boolean = fadesItself

    override fun draw(canvas: Canvas) = drawFaded(canvas) { super.draw(it) }

    override fun dispatchDraw(canvas: Canvas) {
        if (clipping) canvas.withClip(slideClip()) { super.dispatchDraw(this) } else super.dispatchDraw(canvas)
    }

    private companion object {
        const val CORNERS = 4
    }
}
