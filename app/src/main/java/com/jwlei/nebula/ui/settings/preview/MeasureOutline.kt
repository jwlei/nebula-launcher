package com.jwlei.nebula.ui.settings.preview

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.jwlei.nebula.ui.HomeEnds

// Nebula: an end of the home screen in outline on a dark sheet, for a measure
// the preview's own picture has no place for (MeasureMark): at the bottom the
// navigation bar's handle, the dock with its icons, the search bar and the
// grid's last row; at the top the status bar, a search bar under it and the
// grid's first row. How high each stands is the home screen's own number
// (MeasureBands.Foot, HomeEnds.Head), drawn smaller where the card is short
// (EndFit); only how wide and how round they are is made up here. White on
// the sheet, so it reads on any wallpaper.
internal class MeasureOutline(private val density: Float) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = maxOf(1f, density) }
    private val sheet = RectF()
    private val shapes = Array(MAX_SHAPES) { RectF() }
    private val corners = FloatArray(MAX_SHAPES)
    private val solid = BooleanArray(MAX_SHAPES)
    private var count = 0
    private var on = false

    fun clear() {
        on = false
        count = 0
    }

    // The bottom in a card so big; returns how it is fitted in it.
    fun foot(foot: MeasureBands.Foot, width: Int, height: Int): EndFit {
        val fit = EndFit.of(foot, dp(GRID_MORE_DP).toInt(), height)
        begin(width, height)
        if (foot.nav > 0) {
            val half = dp(HANDLE_WIDTH_DP) * fit.scale / 2
            mark(width / 2f - half, width / 2f + half, fit.y(foot.nav / 2), dp(HANDLE_HEIGHT_DP))
        }
        foot.dock?.let { dock ->
            val top = fit.y(dock.to)
            val bottom = fit.y(dock.from)
            val bare = foot.dockSeenTop < dock.to
            val side = dp(DOCK_SIDE_DP)
            if (!bare) shape(dp(DOCK_CORNER_DP) * fit.scale, false).set(side, top, width - side, bottom)
            val seen = fit.y(foot.dockSeenTop)
            val icon = minOf(dp(ICON_DP) * fit.scale, (bottom - seen) * ICON_SHARE).coerceAtLeast(0f)
            icons(width, if (bare) seen else (top + bottom - icon) / 2, icon)
        }
        foot.bar?.let { bar(fit.y(it.to), fit.y(it.from), width) }
        val icon = dp(GRID_MORE_DP) * fit.scale
        icons(width, fit.y(foot.grid) - icon, icon)
        return fit
    }

    // The top in it. rtl: the clock is at the right.
    fun head(head: HomeEnds.Head, width: Int, height: Int, rtl: Boolean): EndFit {
        val fit = EndFit.of(head, dp(GRID_MORE_DP).toInt(), height)
        begin(width, height)
        if (head.status > 0) {
            val middle = fit.y(head.status / 2)
            val tall = dp(STATUS_MARK_DP) * fit.scale
            val side = dp(DOCK_SIDE_DP)
            val atStart = dp(if (rtl) BATTERY_WIDTH_DP else CLOCK_WIDTH_DP)
            val atEnd = dp(if (rtl) CLOCK_WIDTH_DP else BATTERY_WIDTH_DP)
            mark(side, side + atStart, middle, tall)
            mark(width - side - atEnd, width - side, middle, tall)
        }
        head.bar?.let { bar(fit.y(it.first), fit.y(it.second), width) }
        icons(width, fit.y(head.grid), dp(GRID_MORE_DP) * fit.scale)
        return fit
    }

    private fun begin(width: Int, height: Int) {
        on = true
        sheet.set(0f, 0f, width.toFloat(), height.toFloat())
    }

    // A filled pill from left to right, tall high about middle.
    private fun mark(left: Float, right: Float, middle: Float, tall: Float) {
        shape(tall / 2, true).set(left, middle - tall / 2, right, middle + tall / 2)
    }

    private fun bar(top: Float, bottom: Float, width: Int) {
        val side = dp(BAR_SIDE_DP)
        shape((bottom - top) / 2, false).set(side, top, width - side, bottom)
    }

    // A row of icons so big, their tops at top, in columns across the width.
    private fun icons(width: Int, top: Float, size: Float) {
        if (size <= 0f) return
        val side = dp(DOCK_SIDE_DP) * 2
        val column = (width - 2 * side) / ICONS
        repeat(ICONS) { at ->
            val left = side + column * at + (column - size) / 2
            shape(size * ICON_CORNER, true).set(left, top, left + size, top + size)
        }
    }

    // The next shape to set, its corners so round, filled or a line.
    private fun shape(corner: Float, filled: Boolean): RectF {
        val at = count.coerceAtMost(MAX_SHAPES - 1)
        corners[at] = corner
        solid[at] = filled
        count = at + 1
        return shapes[at]
    }

    // shown: how much of it, 0 to 1.
    fun draw(canvas: Canvas, shown: Float) {
        if (!on) return
        paint.style = Paint.Style.FILL
        paint.color = SHEET
        paint.alpha = (SHEET_ALPHA * shown).toInt()
        val round = dp(SHEET_CORNER_DP)
        canvas.drawRoundRect(sheet, round, round, paint)
        paint.color = Color.WHITE
        for (at in 0 until count) {
            paint.style = if (solid[at]) Paint.Style.FILL else Paint.Style.STROKE
            paint.alpha = ((if (solid[at]) ICON_ALPHA else LINE_ALPHA) * shown).toInt()
            canvas.drawRoundRect(shapes[at], corners[at], corners[at], paint)
        }
    }

    private fun dp(value: Float): Float = value * density

    private companion object {
        const val SHEET = 0xFF14161A.toInt()
        const val SHEET_ALPHA = 0xE0
        const val SHEET_CORNER_DP = 12f
        const val LINE_ALPHA = 0xCC
        const val ICON_ALPHA = 0x59
        const val MAX_SHAPES = 16

        // How much of the grid's row shows, and the outline's own sizes.
        const val GRID_MORE_DP = 28f
        const val ICONS = 4
        const val ICON_DP = 28f
        const val ICON_SHARE = 0.6f
        const val ICON_CORNER = 0.3f
        const val DOCK_SIDE_DP = 12f
        const val DOCK_CORNER_DP = 16f
        const val BAR_SIDE_DP = 16f
        const val HANDLE_WIDTH_DP = 72f
        const val HANDLE_HEIGHT_DP = 4f
        const val STATUS_MARK_DP = 8f
        const val CLOCK_WIDTH_DP = 30f
        const val BATTERY_WIDTH_DP = 20f
    }
}
