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
// card beside them. A faint hairline, short of both sides, stands between
// two rows of the same card or block. Each row draws its
// own slice of the card, so a card scrolled half off screen still draws
// right.
// A row others belong to (SettingItem.nested, an Advanced accordion's) heads
// a coloured block they sit inside (SettingsBlocks), 8dp in from the card's
// sides; a second level is a block inside the first.
class SettingsGroupDecoration(context: Context, private val adapter: SettingsAdapter) :
    RecyclerView.ItemDecoration() {

    var cardColor: Int
        get() = cardPaint.color
        set(value) {
            cardPaint.color = value
        }

    // What the blocks are tinted toward while there is no accent.
    var blockFallbackColor: Int = 0

    var dividerColor: Int
        get() = dividerPaint.color
        set(value) {
            dividerPaint.color = value
        }

    // The settings accent, which tints the blocks toward it.
    var accentColor: Int = 0

    private val tint: Int get() = if (accentColor == 0) blockFallbackColor else accentColor

    // The colour inside an outermost block, for a row that draws its own.
    val blockColor: Int get() = SettingsBlocks.body(cardPaint.color, tint, 1)

    private val gutter = context.resources.getDimensionPixelSize(R.dimen.settings_gutter)
    private val inset = context.dp(INSET_DP)
    private val groupGap = context.dp(GROUP_GAP_DP)
    // On a tiled page the search bar's own 8dp bottom padding makes up the
    // rest of the 24dp between it and the first card; a section page's list
    // starts under its toolbar or its preview card.
    private val tiledFirstGap = context.dp(GROUP_GAP_DP - SEARCH_PADDING_DP)
    private val radius = context.dp(CORNER_DP).toFloat()
    private val density = context.dp(1f)
    private val blockSide = context.dp(SettingsBlocks.SIDE_DP)
    private val blockRadius = context.dp(SettingsBlocks.CORNER_DP).toFloat()
    private val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dividerPaint = Paint()
    private val dividerSide = context.dp(DIVIDER_SIDE_DP).toFloat()
    private val dividerHeight = context.dp(DIVIDER_DP).coerceAtLeast(1f)
    private val slice = RectF()
    private val path = Path()
    private val radii = FloatArray(RADII_SIZE)

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val side = gutter + blockSide * adapter.placeOf(position).blocks
        outRect.left = side
        outRect.right = side
        val firstGap = if (adapter.tiled) tiledFirstGap else groupGap
        if (adapter.isGroupCard(position)) {
            outRect.top = gapOver(position) +
                if (adapter.startsCard(position)) inset + gapAbove(position, firstGap) else 0
            outRect.bottom = gapUnder(position) + if (adapter.endsCard(position)) inset else 0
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
            val place = adapter.placeOf(position)
            val top = child.top + child.translationY - gapOver(position)
            val bottom = child.bottom + child.translationY + gapUnder(position)
            val side = (blockSide * place.blocks).toFloat()
            slice.set(
                child.left - side, if (first) top - inset else top,
                child.right + side, if (last) bottom + inset else bottom
            )
            drawRounded(canvas, cardPaint, if (first) radius else 0f, if (last) radius else 0f)
            for (level in 1..place.blocks) drawBlock(canvas, child, position, level)
            if (!last && SettingsBlocks.divided(place, below(position))) drawDivider(canvas, child, position)
        }
    }

    // The row's slice of the block at level: from its head down to its last
    // row, rounded at both ends, reaching over the gaps the blocks inside it
    // leave. The head's own slice is the stronger colour while there is
    // something under it to open.
    private fun drawBlock(canvas: Canvas, child: View, position: Int, level: Int) {
        val place = adapter.placeOf(position)
        val opens = SettingsBlocks.opens(place, above(position), level)
        val closes = SettingsBlocks.closes(level, below(position))
        val side = (blockSide * (place.blocks - level)).toFloat()
        val top = child.top + child.translationY
        val reach = SettingsBlocks.reach(place, below(position), level) * density
        slice.set(
            child.left - side, if (opens) top else top - gapOver(position),
            child.right + side, child.bottom + child.translationY + reach
        )
        val heads = level > place.tray && adapter.hasRowsUnder(position)
        blockPaint.color =
            if (heads) SettingsBlocks.head(cardColor, tint, level) else SettingsBlocks.body(cardColor, tint, level)
        drawRounded(canvas, blockPaint, if (opens) blockRadius else 0f, if (closes) blockRadius else 0f)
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

    // In a block it starts where the rows' text does.
    private fun drawDivider(canvas: Canvas, child: View, position: Int) {
        val bottom = child.bottom + child.translationY
        val start = if (adapter.placeOf(position).tray == 0) {
            dividerSide
        } else {
            adapter.textStart(position) * density
        }
        val mirrored = child.layoutDirection == View.LAYOUT_DIRECTION_RTL
        canvas.drawRect(
            child.left + if (mirrored) dividerSide else start, bottom - dividerHeight,
            child.right - if (mirrored) start else dividerSide, bottom, dividerPaint
        )
    }

    // The rows around one on its card, or nothing's place past its ends.
    private fun above(position: Int) =
        if (adapter.startsCard(position)) NOWHERE else adapter.placeOf(position - 1)

    private fun below(position: Int) =
        if (adapter.endsCard(position)) NOWHERE else adapter.placeOf(position + 1)

    private fun gapOver(position: Int): Int =
        (SettingsBlocks.gapOver(adapter.placeOf(position), above(position)) * density).toInt()

    private fun gapUnder(position: Int): Int =
        (SettingsBlocks.gapUnder(adapter.placeOf(position), below(position)) * density).toInt()

    private companion object {
        private val NOWHERE = SettingsBlocks.Place(0)

        private const val INSET_DP = 4
        private const val DIVIDER_SIDE_DP = 20
        private const val DIVIDER_DP = 0.5f
        private const val GROUP_GAP_DP = 24
        private const val SEARCH_PADDING_DP = 8
        private const val CORNER_DP = 20
        private const val RADII_TOP_END = 4
        private const val RADII_SIZE = 8
    }
}
