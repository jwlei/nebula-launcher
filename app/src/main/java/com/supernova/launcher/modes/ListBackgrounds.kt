package com.supernova.launcher.modes

import android.graphics.Outline
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.core.view.isVisible
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId

// What the A-Z list stands on: the apps' container, under their rows, and the
// whole list's background under that, which goes behind the letters and the
// search button too. Both are drawn from the rows' piece, which lies under
// the others (WorkspacePagerAdapter).
class ListBackgrounds(private val piece: FrameLayout, private val rows: View) {

    private val panel = View(piece.context)
    private val container = View(piece.context)
    private var beside: List<View> = emptyList()

    init {
        for (view in listOf(panel, container)) {
            piece.addView(
                view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
        }
        piece.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> spread() }
        rows.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) =
                outline.setRoundRect(0, 0, view.width, view.height, view.dp(RADIUS_DP))
        }
    }

    // The pieces the whole list's background is behind, wherever on the page
    // they are.
    fun spreadBehind(pieces: List<View>) {
        beside = pieces
        pieces.forEach { it.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> spread() } }
    }

    fun wear(look: ListLook) {
        panel.isVisible = look.panel != null
        look.panel?.let { panel.wearSurface(it, SurfaceId.LIST_PANEL, RADIUS_DP) }
        container.isVisible = look.container != null
        look.container?.let { container.wearSurface(it, SurfaceId.LIST_APPS, RADIUS_DP) }
        rows.clipToOutline = look.container != null
        // On the whole list's background the container stands in from its edge.
        val inset = if (look.panel != null) piece.dp(PANEL_INSET_DP) else 0
        container.standIn(inset, inset)
        rows.standIn(inset, inset)
        spread()
    }

    private fun spread() {
        if (!panel.isVisible) return
        val holder = piece.parent as? ViewGroup ?: return
        val area = Rect(0, 0, piece.width, piece.height)
        beside.filter { it.isInside(holder) }.forEach { other ->
            val at = Rect(0, 0, other.width, other.height)
            holder.offsetDescendantRectToMyCoords(other, at)
            at.offset(-piece.left, -piece.top)
            area.union(at)
        }
        panel.layout(area.left, area.top, area.right, area.bottom)
    }

    private fun View.isInside(holder: ViewGroup): Boolean =
        generateSequence(parent) { it.parent }.any { it === holder }

    private companion object {
        const val RADIUS_DP = 24f
        const val PANEL_INSET_DP = 8
    }
}

// This view drawn as a surface is: its colour, border and blur.
internal fun View.wearSurface(resolved: ResolvedSurface, surface: SurfaceId, radiusDp: Float) {
    background = GradientDrawable().apply {
        setColor(resolved.surface)
        cornerRadius = dp(radiusDp)
    }
    Backdrop.apply(this, surface)
    SurfaceBorder.apply(this, resolved.outline, resources.displayMetrics.density)
}

// In a frame, in from its edges. Asks for a layout only when that changes:
// it runs on every state.
internal fun View.standIn(sides: Int, ends: Int) {
    val params = layoutParams as FrameLayout.LayoutParams
    if (params.leftMargin == sides && params.topMargin == ends) return
    params.setMargins(sides, ends, sides, ends)
    layoutParams = params
}
