package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp

// The cards of a settings page: each run of rows between Headers sits on
// one rounded card, the settings gutter in from the sides, with a 4dp inset above its first
// row and below its last and a hairline between rows from the text line
// (72dp in on a tiled page, past the icon tiles; 16dp on a section page) to
// the edge. 24dp separates a card from the next group's label, or from the
// card an Accordion heads; the label sits 8dp over its card (its own
// padding); the Cards page's entries stand 12dp apart, and from the
// card beside them. Each row draws its
// own slice of the card, so a card scrolled half off screen still draws
// right.
// Rows that only show while the row above them is on (SettingItem.nested)
// sit on a tray: a tinted, rounded inset under that row, 8dp in from the
// card's sides, with 8dp of card below it. A second level sits on a deeper
// tray inside the first. The tray, not a hairline, says whose rows they are.
class SettingsGroupDecoration(context: Context, private val adapter: SettingsAdapter) :
    RecyclerView.ItemDecoration() {

    var cardColor: Int
        get() = cardPaint.color
        set(value) {
            cardPaint.color = value
        }

    var dividerColor: Int
        get() = dividerPaint.color
        set(value) {
            dividerPaint.color = value
        }

    // The settings accent, which tints the trays toward it.
    var accentColor: Int = 0

    private val gutter = context.resources.getDimensionPixelSize(R.dimen.settings_gutter)
    private val inset = context.dp(INSET_DP)
    private val groupGap = context.dp(GROUP_GAP_DP)
    // On a tiled page the search bar's own 8dp bottom padding makes up the
    // rest of the 24dp between it and the first card; a section page's list
    // starts under its toolbar or its preview card.
    private val tiledFirstGap = context.dp(GROUP_GAP_DP - SEARCH_PADDING_DP)
    private val radius = context.dp(CORNER_DP).toFloat()
    private val tiledDividerStart = context.dp(TILED_DIVIDER_START_DP)
    private val dividerStart = context.dp(DIVIDER_START_DP)
    private val dividerHeight = context.dp(DIVIDER_DP).coerceAtLeast(1)
    private val traySide = context.dp(TRAY_SIDE_DP)
    private val trayGap = context.dp(TRAY_GAP_DP)
    private val trayRadius = context.dp(TRAY_CORNER_DP).toFloat()
    private val trayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dividerPaint = Paint()
    private val slice = RectF()
    private val path = Path()
    private val radii = FloatArray(RADII_SIZE)

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val depth = adapter.trayDepth(position)
        outRect.left = gutter + traySide * depth
        outRect.right = gutter + traySide * depth
        val firstGap = if (adapter.tiled) tiledFirstGap else groupGap
        if (adapter.isGroupCard(position)) {
            if (adapter.startsCard(position)) outRect.top = inset + gapAbove(position, firstGap)
            outRect.bottom = closingGap(position) + if (adapter.endsCard(position)) inset else 0
        } else {
            outRect.top = if (position == 0) firstGap else groupGap
        }
    }

    // A card under its label sits 8dp under it (the label's padding); one
    // that follows another card stands clear of it.
    private fun gapAbove(position: Int, firstGap: Int): Int = when {
        position == 0 -> firstGap
        adapter.isLabel(position - 1) -> 0
        !adapter.isGroupCard(position - 1) -> groupGap
        else -> groupGap
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val dividerStart = if (adapter.tiled) tiledDividerStart else dividerStart
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION || !adapter.isGroupCard(position)) continue
            val first = adapter.startsCard(position)
            val last = adapter.endsCard(position)
            val depth = adapter.trayDepth(position)
            val top = child.top + child.translationY
            val bottom = child.bottom + child.translationY + closingGap(position)
            val side = (traySide * depth).toFloat()
            slice.set(
                child.left - side, if (first) top - inset else top,
                child.right + side, if (last) bottom + inset else bottom
            )
            drawRounded(canvas, cardPaint, if (first) radius else 0f, if (last) radius else 0f)
            drawTrays(canvas, child, position, depth)
            if (depth == 0 && dividesBelow(position)) drawDivider(canvas, child, dividerStart)
        }
    }

    // Tray 1 is the outermost. Each one runs from the row under the row it
    // belongs to down to its last row, rounded where it starts and ends,
    // and reaches over the gaps the deeper trays leave as they close.
    private fun drawTrays(canvas: Canvas, child: View, position: Int, depth: Int) {
        if (depth == 0) return
        val above = if (adapter.startsCard(position)) 0 else adapter.trayDepth(position - 1)
        val below = depthBelow(position)
        val top = child.top + child.translationY
        val bottom = child.bottom + child.translationY
        val tint = if (accentColor == 0) dividerPaint.color else accentColor
        for (level in 1..depth) {
            val side = (traySide * (depth - level)).toFloat()
            val closingDeeper = trayReach(depth, below, level) * trayGap
            slice.set(child.left - side, top, child.right + side, bottom + closingDeeper)
            trayPaint.color = ColorUtils.blendARGB(cardPaint.color, tint, TRAY_TINT * level)
            drawRounded(
                canvas, trayPaint,
                if (above < level) trayRadius else 0f,
                if (below < level) trayRadius else 0f
            )
        }
    }

    private fun drawRounded(canvas: Canvas, paint: Paint, upper: Float, lower: Float) {
        // Corner pairs (x, y) clockwise from top left: the top two,
        // then the bottom two.
        radii.fill(upper, 0, RADII_TOP_END)
        radii.fill(lower, RADII_TOP_END, RADII_SIZE)
        path.reset()
        path.addRoundRect(slice, radii, Path.Direction.CW)
        canvas.drawPath(path, paint)
    }

    // Nested rows' hairlines go on top, over anything the row draws (the
    // search-landing wash).
    override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val dividerStart = if (adapter.tiled) tiledDividerStart else dividerStart
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION || !adapter.isBand(position)) continue
            if (dividesBelow(position)) drawDivider(canvas, child, dividerStart)
        }
    }

    // A hairline only between rows on the same level: a tray opening under
    // a row joins it, and one closing leaves its gap instead.
    private fun dividesBelow(position: Int): Boolean =
        !adapter.endsCard(position) && hairlineBetween(adapter.trayDepth(position), depthBelow(position))

    private fun depthBelow(position: Int): Int =
        if (adapter.endsCard(position)) 0 else adapter.trayDepth(position + 1)

    // The card left under the row by the trays that end on it.
    private fun closingGap(position: Int): Int =
        traysClosing(adapter.trayDepth(position), depthBelow(position)) * trayGap

    private fun drawDivider(canvas: Canvas, child: View, start: Int) {
        val bottom = child.bottom + child.translationY
        canvas.drawRect(
            child.left.toFloat() + start, bottom - dividerHeight, child.right.toFloat(), bottom, dividerPaint
        )
    }

    companion object {
        // The trays that end on a row at depth, over one at depthBelow: each
        // leaves a gap of card under it.
        fun traysClosing(depth: Int, depthBelow: Int): Int = (depth - depthBelow).coerceAtLeast(0)

        // How many of those gaps tray `level` reaches down over: the ones
        // the trays inside it leave.
        fun trayReach(depth: Int, depthBelow: Int, level: Int): Int =
            (depth - maxOf(depthBelow, level)).coerceAtLeast(0)

        fun hairlineBetween(depth: Int, depthBelow: Int): Boolean = depth == depthBelow

        private const val INSET_DP = 4
        private const val GROUP_GAP_DP = 24
        private const val SEARCH_PADDING_DP = 8
        private const val CORNER_DP = 20
        private const val TILED_DIVIDER_START_DP = 72
        private const val DIVIDER_START_DP = 16
        private const val DIVIDER_DP = 1
        private const val TRAY_SIDE_DP = 8
        private const val TRAY_GAP_DP = 8
        private const val TRAY_CORNER_DP = 14
        private const val TRAY_TINT = 0.09f
        private const val RADII_TOP_END = 4
        private const val RADII_SIZE = 8
    }
}
