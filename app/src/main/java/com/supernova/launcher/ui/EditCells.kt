package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.withTranslation
import androidx.core.view.children
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.EditBar
import kotlin.math.hypot

// Nebula: the outlines of the grid's cells on edit mode's small pages
// (EditStageBack, so a page's icons and widgets lie over them). They light up
// one after the other from where the home screen was held, as the pages
// shrink, and go out as edit mode closes. Off by their switch on edit mode's
// settings page (EditBar.cells).
internal class EditCells(private val pager: ViewPager2, private val redraw: () -> Unit) {

    private val density = pager.resources.displayMetrics.density

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
    }
    private val light = CellLight(Motion.OUT::getInterpolation)

    private val area = Rect()
    private var cols = 0
    private var rows = 0

    // Where the home screen was held, in the window's px: a page at full size
    // is the window. Null for the middle of the page.
    private var held: PointF? = null
    private var ms = CellLight.TOTAL_MS
    private var clock: ValueAnimator? = null

    // What was still lit as edit mode opened again half way closed, and
    // whether it is closing.
    private var kept = 0f
    private var closing = false

    // open: how far edit mode is in now.
    fun lightUp(prefs: LauncherPrefs, heldAt: PointF?, open: Float) {
        stop()
        val on = EditBar.of(prefs).cells
        cols = if (on) prefs.gridCols else 0
        rows = if (on) prefs.gridRows else 0
        held = heldAt
        kept = if (closing) CellLight.leaving(open) else 0f
        closing = false
        ms = CellLight.TOTAL_MS
        val length = Animations.duration(prefs, CellLight.TOTAL_MS.toLong())
        if (!Animations.enabled(prefs) || length <= 0L || cols <= 0) return
        ms = 0f
        clock = ValueAnimator.ofFloat(0f, CellLight.TOTAL_MS).apply {
            duration = length
            interpolator = null
            addUpdateListener {
                ms = it.animatedValue as Float
                redraw()
            }
            start()
        }
    }

    // They go out with edit mode itself. Closed before all were lit, the rest
    // stay dark.
    fun goOut() {
        stop()
        closing = true
    }

    private fun stop() {
        clock.also { clock = null }?.cancel()
    }

    // Every page the pager has, at its place in the row.
    fun draw(canvas: Canvas, open: Float, place: (Float) -> EditCarousel.Page) {
        val list = pager.getChildAt(0) as? ViewGroup ?: return
        if (cols <= 0 || pager.width <= 0 || pager.alpha == 0f) return
        list.children.forEach { page ->
            val at = place(page.left / pager.width.toFloat())
            canvas.withTranslation(at.left, at.top) {
                scale(at.scale, at.scale)
                drawPage(this, page, at.scale, page.left.toFloat(), open)
            }
        }
    }

    // One page, on a canvas in the window's px that is drawn at scale. aside:
    // how far the page is from the one that was held. The page that adds one
    // has no cells.
    fun drawPage(canvas: Canvas, page: View, scale: Float, aside: Float, open: Float) {
        val grid: View = page.findViewById(R.id.workspaceCanvas) ?: return
        area.set(grid.left, grid.top, grid.right, grid.bottom)
        area.offset(pager.left, pager.top)
        if (cols <= 0 || rows <= 0 || area.isEmpty) return
        val cellW = area.width() / cols.toFloat()
        val cellH = area.height() / rows.toFloat()
        val fromX = (held?.x ?: area.exactCenterX()) - aside
        val fromY = held?.y ?: area.exactCenterY()
        val reach = CellLight.reach(
            fromX + aside - area.left, fromY - area.top, area.right - fromX - aside, area.bottom - fromY
        )
        val full = CellLight.opacity(cols * rows) * if (closing) CellLight.leaving(open) else 1f
        val inset = INSET_DP * density
        val round = ROUND_DP * density
        line.strokeWidth = LINE_DP * density / scale
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val left = area.left + col * cellW
                val top = area.top + row * cellH
                val away = hypot(left + cellW / 2f - fromX, top + cellH / 2f - fromY)
                val lit = maxOf(light.lit(ms, away, reach), kept)
                line.alpha = (full * lit * OPAQUE).toInt()
                if (line.alpha == 0) continue
                canvas.drawRoundRect(
                    left + inset, top + inset, left + cellW - inset, top + cellH - inset, round, round, line
                )
            }
        }
    }

    private companion object {
        const val LINE_DP = 1f
        const val INSET_DP = 4f
        const val ROUND_DP = 16f
        const val OPAQUE = 255
    }
}

// When each cell lights up, and how bright, for tests. ease: a cell's own
// fade, from 0 to 1.
internal class CellLight(private val ease: (Float) -> Float) {

    // A cell's share of its full brightness at ms, away px from the held
    // point; reach: the farthest a cell can be.
    fun lit(ms: Float, away: Float, reach: Float): Float {
        val since = (ms - delay(away, reach)) / CELL_MS
        return when {
            since <= 0f -> 0f
            since >= 1f -> 1f
            else -> ease(since)
        }
    }

    companion object {
        // The nearest cell starts as the page begins to shrink, the farthest
        // SPREAD_MS later.
        const val TOTAL_MS = 340f
        private const val FIRST_MS = 60f
        private const val SPREAD_MS = 130f
        private const val CELL_MS = 150f

        fun delay(away: Float, reach: Float): Float =
            FIRST_MS + SPREAD_MS * if (reach <= 0f) 0f else (away / reach).coerceIn(0f, 1f)

        // From the held point to the farthest corner of the grid, by how far
        // it is from each edge.
        fun reach(left: Float, top: Float, right: Float, bottom: Float): Float =
            hypot(maxOf(left, right), maxOf(top, bottom))

        // Out in the first half of the way back, before the page is full size.
        fun leaving(open: Float): Float = ((open - HALF) / HALF).coerceIn(0f, 1f)

        // The outlines of a dense grid lie close, and would cover the page
        // at the brightness a common one has.
        fun opacity(cells: Int): Float =
            if (cells <= COMMON_CELLS) OPACITY else maxOf(OPACITY * COMMON_CELLS / cells, FAINTEST)

        private const val HALF = 0.5f
        private const val COMMON_CELLS = 30
        private const val OPACITY = 0.45f
        private const val FAINTEST = 0.18f
    }
}
