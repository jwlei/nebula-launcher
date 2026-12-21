package com.supernova.launcher.modes

import android.graphics.Outline
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceGradients
import com.supernova.launcher.ui.theme.SurfaceId

// What the A-Z list stands on: the apps' container, under their rows, and the
// whole list's background under that, which goes behind the letters and the
// search button too. Both are drawn from the shelf, which lies under the
// others in their frame (ListFrame).
class ListBackgrounds(private val piece: FrameLayout, private val rows: View) {

    private val panel = View(piece.context)
    private val container = View(piece.context)
    private var beside: List<View> = emptyList()
    private var behindNav = false

    // The pager, while it lets the background out past its own end, and
    // whether it cut its pages before.
    private var opened: ViewPager2? = null
    private var cutBefore = true

    init {
        for (view in listOf(panel, container)) {
            piece.addView(
                view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
        }
        piece.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> spread() }
        piece.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                piece.post(::spread)
            }

            override fun onViewDetachedFromWindow(v: View) = close()
        })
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
        behindNav = look.panel != null && look.list.behindNav
        look.panel?.let { panel.wearSurface(it, SurfaceId.LIST_PANEL, RADIUS_DP, squareBottom = behindNav) }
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
        if (!behindNav) close()
        if (!panel.isVisible) return
        val holder = piece.parent as? ViewGroup ?: return
        val area = Rect(0, 0, piece.width, piece.height)
        beside.filter { it.isInside(holder) }.forEach { other ->
            val at = Rect(0, 0, other.width, other.height)
            holder.offsetDescendantRectToMyCoords(other, at)
            at.offset(-piece.left, -piece.top)
            area.union(at)
        }
        if (behindNav) reach(area)
        panel.layout(area.left, area.top, area.right, area.bottom)
    }

    // area run to the sides of the page and the bottom of the screen, as a
    // dock behind the navigation bar is. A preview's page is its own screen.
    private fun reach(area: Rect) {
        val over = generateSequence(piece.parent) { it.parent }.filterIsInstance<ViewGroup>()
        val onPager = over.firstOrNull { it.parent?.parent is ViewPager2 }
        val page = onPager ?: piece.parent as ViewGroup
        val at = page.placeOfPiece()
        area.left = -at.left
        area.right = page.width - at.left
        area.bottom = page.height - at.top
        if (onPager == null) return
        val root = piece.rootView as? ViewGroup ?: return
        area.bottom = root.height - root.placeOfPiece().top
        over.takeWhile { it !is ViewPager2 }.forEach { it.clipChildren = false }
        open(onPager.parent.parent as ViewPager2, root)
    }

    private fun ViewGroup.placeOfPiece(): Rect =
        Rect(0, 0, piece.width, piece.height).also { offsetDescendantRectToMyCoords(piece, it) }

    // Down to the screen's end, and no wider: the next page lies beside it.
    // Up to the screen's top as well: the home screen's pager starts under
    // the status bar and lets a widget show over its top (setupWorkspace),
    // and a cut at the pager's own top took the top off a clock there.
    private fun open(pager: ViewPager2, root: ViewGroup) {
        val top = Rect().also { root.offsetDescendantRectToMyCoords(pager, it) }.top
        if (opened !== pager) cutBefore = pager.clipChildren
        pager.clipChildren = false
        pager.clipBounds = Rect(0, -top, pager.width, root.height - top)
        opened = pager
    }

    // As it was: the home screen's pager never cut its pages.
    private fun close() {
        opened?.clipChildren = cutBefore
        opened?.clipBounds = null
        opened = null
    }

    private fun View.isInside(holder: ViewGroup): Boolean =
        generateSequence(parent) { it.parent }.any { it === holder }

    private companion object {
        const val RADIUS_DP = 24f
        const val PANEL_INSET_DP = 8
    }
}

// This view drawn as a surface is: its colour, border and blur.
internal fun View.wearSurface(
    resolved: ResolvedSurface, surface: SurfaceId, radiusDp: Float, squareBottom: Boolean = false
) {
    background = GradientDrawable().apply {
        SurfaceGradients.fill(this, surface, resolved.surface)
        val radius = dp(radiusDp)
        if (squareBottom) {
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        } else {
            cornerRadius = radius
        }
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
