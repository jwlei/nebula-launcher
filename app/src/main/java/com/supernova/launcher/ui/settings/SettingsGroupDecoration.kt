package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp

// The cards of a settings page: each run of rows between Headers sits on
// one rounded card, the settings gutter in from the sides, with a 4dp inset above its first
// row and below its last. 24dp separates a card from the next group's label, or from the
// card an Accordion heads; the label sits 8dp over its card (its own
// padding); the Cards page's entries stand 12dp apart, and from the
// card beside them. No line divides the rows. Each row draws its
// own slice of the card, so a card scrolled half off screen still draws
// right.
// Rows that only show while the row above them is on (SettingItem.nested),
// and an open Advanced accordion's rows, sit on a tray (SettingsTray): a
// tinted, rounded inset under that row, 8dp in from the card's sides, with
// 8dp of card below it. A second level sits on a deeper
// tray inside the first. The tray says whose rows they are.
class SettingsGroupDecoration(context: Context, private val adapter: SettingsAdapter) :
    RecyclerView.ItemDecoration() {

    var cardColor: Int
        get() = cardPaint.color
        set(value) {
            cardPaint.color = value
        }

    // What the trays are tinted toward while there is no accent.
    var trayFallbackColor: Int = 0

    // The settings accent, which tints the trays toward it.
    var accentColor: Int = 0

    // The tray at level (SettingsTray), for a row that draws its own.
    fun trayColor(level: Int): Int =
        SettingsTray.color(cardPaint.color, if (accentColor == 0) trayFallbackColor else accentColor, level)

    private val gutter = context.resources.getDimensionPixelSize(R.dimen.settings_gutter)
    private val inset = context.dp(INSET_DP)
    private val groupGap = context.dp(GROUP_GAP_DP)
    // On a tiled page the search bar's own 8dp bottom padding makes up the
    // rest of the 24dp between it and the first card; a section page's list
    // starts under its toolbar or its preview card.
    private val tiledFirstGap = context.dp(GROUP_GAP_DP - SEARCH_PADDING_DP)
    private val radius = context.dp(CORNER_DP).toFloat()
    private val traySide = context.dp(SettingsTray.SIDE_DP)
    private val trayGap = context.dp(SettingsTray.GAP_DP)
    private val trayRadius = context.dp(SettingsTray.CORNER_DP).toFloat()
    private val trayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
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
        for (level in 1..depth) {
            val side = (traySide * (depth - level)).toFloat()
            val closingDeeper = trayReach(depth, below, level) * trayGap
            slice.set(child.left - side, top, child.right + side, bottom + closingDeeper)
            trayPaint.color = trayColor(level)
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

    private fun depthBelow(position: Int): Int =
        if (adapter.endsCard(position)) 0 else adapter.trayDepth(position + 1)

    // The card left under the row by the trays that end on it.
    private fun closingGap(position: Int): Int =
        traysClosing(adapter.trayDepth(position), depthBelow(position)) * trayGap

    companion object {
        // The trays that end on a row at depth, over one at depthBelow: each
        // leaves a gap of card under it.
        fun traysClosing(depth: Int, depthBelow: Int): Int = (depth - depthBelow).coerceAtLeast(0)

        // How many of those gaps tray `level` reaches down over: the ones
        // the trays inside it leave.
        fun trayReach(depth: Int, depthBelow: Int, level: Int): Int =
            (depth - maxOf(depthBelow, level)).coerceAtLeast(0)

        private const val INSET_DP = 4
        private const val GROUP_GAP_DP = 24
        private const val SEARCH_PADDING_DP = 8
        private const val CORNER_DP = 20
        private const val RADII_TOP_END = 4
        private const val RADII_SIZE = 8
    }
}
