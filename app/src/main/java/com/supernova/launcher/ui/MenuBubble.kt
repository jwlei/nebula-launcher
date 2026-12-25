package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.supernova.launcher.ui.backdrop.BubbleDrawable
import com.supernova.launcher.ui.backdrop.PointedDrawable
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.SurfaceBorder

// Nebula: the popup menu's slab (its Block and Android 12 styles; a pill is
// a slab of its own): the plate, its border and lift round the rows, with
// room on one edge for the arrow. The rows clip to the round corners
// themselves, since the plate is larger than they are.
@SuppressLint("ViewConstructor")
class MenuBubble(
    private val rows: View,
    surface: ResolvedSurface,
    private val cornerPx: Float
) : FrameLayout(rows.context) {

    private val density = resources.displayMetrics.density
    private val plate = BubbleDrawable(surface.surface, cornerPx)

    private val dissolved = dissolvePx(surface.outline, density).toInt()

    // None on a faded border, whose edge is no line to stand on.
    private val arrowPx = if (surface.outline.fades) 0 else (ARROW_DP * density).toInt()

    // How near the menu's side the arrow can stand: past the round corner.
    // Null for a menu without one.
    val inset: Float? = if (arrowPx == 0) null else cornerPx + PointedDrawable.halfWidth(arrowPx.toFloat())

    init {
        background = plate
        SurfaceBorder.apply(plate, surface.outline, density)
        rows.outlineProvider = RoundOutline(cornerPx)
        rows.clipToOutline = true
        addView(rows, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    // Room for the arrow, for a measure that is to count it; which edge is
    // not known until then. How much it takes.
    fun makeRoom(): Int {
        setPadding(0, arrowPx, 0, 0)
        return arrowPx
    }

    // up: the menu hangs below what it was opened from. tipX: where the
    // arrow stands, or null for none, its room given back.
    fun point(up: Boolean, tipX: Float?) {
        val room = if (tipX == null) 0 else arrowPx
        if (up) setPadding(0, room, 0, 0) else setPadding(0, 0, 0, room)
        val edge = if (up) PointedDrawable.Edge.TOP else PointedDrawable.Edge.BOTTOM
        plate.arrow = tipX?.let { PointedDrawable.Arrow(edge, it, arrowPx.toFloat()) }
    }

    // Uncovers the menu from its arrow's edge to its full height as it opens.
    // Only the drawing is cut: the rows take touches from the first frame.
    internal fun unroll(above: Boolean, speed: Float) {
        val cut = UnrolledOutline(cornerPx)
        val least = paddingTop + paddingBottom + (2 * cornerPx).toInt()
        rows.outlineProvider = cut
        val whole = {
            plate.shown = null
            rows.outlineProvider = RoundOutline(cornerPx)
        }
        playOpening((MenuAnimation.UNROLL.openMs * speed).toLong(), Motion.OUT, done = whole) { share ->
            val slab = UnrollMath.shown(share, height, least, fromTop = !above)
            plate.shown = slab.top..slab.bottom
            cut.shown = UnrollMath.rows(slab, height, dissolved, fromTop = !above)
            rows.invalidateOutline()
        }
    }

    companion object {
        private const val ARROW_DP = 8
        private const val CORNER_DP = 20
        private const val ROOMY_CORNER_DP = 28

        fun cornerPx(style: PopupMenuStyle, density: Float): Float =
            ((if (style == PopupMenuStyle.ANDROID12) ROOMY_CORNER_DP else CORNER_DP) * density).toInt().toFloat()

        // How far in from its edge a faded border (EdgeFade) has rubbed out
        // more of the slab than it left, 0 for any other.
        fun dissolvePx(outline: SurfaceBorder.Outline, density: Float): Float =
            if (outline.fades) SurfaceBorder.fadeDp(outline.widthDp) * density * DISSOLVED_SHARE else 0f

        // It starts a quarter of its width outside the edge.
        private const val DISSOLVED_SHARE = 0.35f
    }
}
