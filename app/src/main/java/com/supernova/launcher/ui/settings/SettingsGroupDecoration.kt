package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import androidx.core.graphics.withSave
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp
import java.util.WeakHashMap

// The cards of a settings page: each run of rows between Headers sits on
// one rounded card, the settings gutter in from the sides, with a 4dp inset above its first
// row and below its last. 24dp separates a card from the next group's label, or from the
// card an Accordion heads; the label sits 8dp over its card (its own
// padding); the Cards page's entries stand 12dp apart, and from the
// card beside them. A faint hairline, short of both sides, stands between
// two rows of the same card or block. Each row draws its
// own slice of the card, so a card scrolled half off screen still draws
// right.
// An open row others belong to (SettingItem.nested, an Advanced accordion's)
// is tinted with them, from edge to edge of the card (SettingsBlocks); while
// it opens or closes, the card and the tint follow the rows (FoldAnimator).
class SettingsGroupDecoration(context: Context, private val adapter: SettingsAdapter) :
    RecyclerView.ItemDecoration() {

    var cardColor: Int
        get() = cardPaint.color
        set(value) {
            cardPaint.color = value
        }

    // What an open block is tinted toward while there is no accent.
    var tintFallbackColor: Int = 0

    var dividerColor: Int
        get() = dividerPaint.color
        set(value) {
            dividerPaint.color = value
        }

    // Whether the list starts right under the toolbar, with no preview between:
    // a label first on it stands as near its title as to its own card.
    var underToolbar = false

    // The settings accent, which tints an open block toward it.
    var accentColor: Int = 0

    private val gutter = context.resources.getDimensionPixelSize(R.dimen.settings_gutter)
    private val inset = context.dp(INSET_DP)
    private val groupGap = context.dp(GROUP_GAP_DP)
    // On a tiled page the search bar's own 8dp bottom padding makes up the
    // rest of the 24dp between it and the first card; a section page's list
    // starts under its toolbar or its preview card.
    private val tiledFirstGap = context.dp(GROUP_GAP_DP - SEARCH_PADDING_DP)
    private val labelGap = context.dp(LABEL_GAP_DP)
    private val radius = context.resources.getDimension(R.dimen.radius_card)
    private val density = context.dp(1f)
    private val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stripHeight = context.dp(STRIP_DP).toFloat()

    // How each row was last drawn and placed, for one that is on its way out:
    // the adapter no longer knows it.
    private val drawn = WeakHashMap<View, Slice>()
    private val offsets = WeakHashMap<View, Rect>()

    // A row's slice of its card: whether it is the card's first or last, its
    // place and the next row's, and where its text starts.
    private class Slice(
        val first: Boolean,
        val last: Boolean,
        val place: SettingsBlocks.Place,
        val below: SettingsBlocks.Place,
        val textStart: Int
    )
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dividerPaint = Paint()
    private val dividerSide = context.dp(DIVIDER_SIDE_DP).toFloat()
    private val dividerHeight = context.dp(DIVIDER_DP).coerceAtLeast(1f)
    private val slice = RectF()
    private val path = Path()
    private val radii = FloatArray(RADII_SIZE)

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) {
            offsets[view]?.let(outRect::set)
            return
        }
        val firstGap = if (adapter.tiled) tiledFirstGap else groupGap
        outRect.left = gutter
        outRect.right = gutter
        if (adapter.isGroupCard(position)) {
            outRect.top = if (adapter.startsCard(position)) inset + gapAbove(position, firstGap) else 0
            outRect.bottom = if (adapter.endsCard(position)) inset else 0
        } else {
            outRect.top = when {
                position != 0 -> groupGap
                underToolbar && adapter.isLabel(position) -> labelGap
                else -> firstGap
            }
        }
        offsets[view] = Rect(outRect)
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
        val tracks = (parent.itemAnimator as? FoldAnimator)?.tracks.orEmpty()
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val row = sliceOf(parent, child, tracks) ?: continue
            val edge = tracks.firstOrNull { it.view === child }?.edge
            if (edge == null) {
                drawSlice(canvas, child, row, tracks)
            } else {
                canvas.withSave {
                    clipRect(0f, edge, parent.width.toFloat(), parent.height.toFloat())
                    drawSlice(canvas, child, row, tracks)
                }
            }
        }
    }

    // The row as the page has it, or as it last was while it leaves, or
    // while the rows under it or its own foot do; null outside the cards.
    private fun sliceOf(parent: RecyclerView, child: View, tracks: List<FoldTrack>): Slice? {
        val position = parent.getChildAdapterPosition(child)
        val closing = tracks.any {
            (it.over === child && it.kind == FoldTrack.Kind.REMOVE) || (it.view === child && it.stretch > 0f)
        }
        if (position == RecyclerView.NO_POSITION || closing) return drawn[child]
        val slice = if (adapter.isGroupCard(position)) sliceAt(position) else null
        if (slice == null) drawn.remove(child) else drawn[child] = slice
        return slice
    }

    private fun sliceAt(position: Int): Slice {
        val last = adapter.endsCard(position)
        val below = if (last) SettingsBlocks.Place(0) else adapter.placeOf(position + 1)
        return Slice(
            adapter.startsCard(position), last, adapter.placeOf(position), below, adapter.textStart(position)
        )
    }

    private fun drawSlice(canvas: Canvas, child: View, row: Slice, tracks: List<FoldTrack>) {
        val foot = tracks.firstOrNull { it.view === child }?.foot ?: 0f
        val top = child.top + child.translationY
        val bottom = child.bottom + child.translationY + foot
        slice.set(
            child.left.toFloat(), if (row.first) top - inset else top,
            child.right.toFloat(), if (row.last) bottom + inset else bottom
        )
        val upper = if (row.first) radius else 0f
        val lower = if (row.last) radius else 0f
        drawRounded(canvas, cardPaint, upper, lower)
        if (row.place.tinted) {
            if (SettingsBlocks.meets(row.place, row.below)) slice.bottom -= stripHeight
            val toward = if (accentColor == 0) tintFallbackColor else accentColor
            blockPaint.color = SettingsBlocks.tint(cardColor, toward, openness(child, row, tracks))
            drawRounded(canvas, blockPaint, upper, lower)
        }
        if (!row.last && SettingsBlocks.divided(row.place, row.below)) drawDivider(canvas, child, row)
    }

    // How open the tinted block the row is in is: part of the way while the
    // card's own group opens or closes, not while one inside it does.
    private fun openness(child: View, row: Slice, tracks: List<FoldTrack>): Float {
        val track = tracks.firstOrNull { it.over === child }
            ?: tracks.firstOrNull { it.view === child && (it.over != null || it.stretch != 0f) }
        val head = track?.over?.takeIf { it !== child }?.let { drawn[it] } ?: row
        // A row that grows is its own group only with none under it.
        val folds = track?.over != null || row.below.depth == 0
        return if (track != null && folds && head.place.depth == 0) track.openness else 1f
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
    private fun drawDivider(canvas: Canvas, child: View, row: Slice) {
        val bottom = child.bottom + child.translationY
        val start = if (row.place.depth == 0) dividerSide else row.textStart * density
        val mirrored = child.layoutDirection == View.LAYOUT_DIRECTION_RTL
        canvas.drawRect(
            child.left + if (mirrored) dividerSide else start, bottom - dividerHeight,
            child.right - if (mirrored) start else dividerSide, bottom, dividerPaint
        )
    }

    private companion object {
        private const val INSET_DP = 4
        private const val DIVIDER_SIDE_DP = 20
        private const val DIVIDER_DP = 0.5f
        private const val STRIP_DP = 4
        private const val GROUP_GAP_DP = 24
        private const val SEARCH_PADDING_DP = 8
        private const val LABEL_GAP_DP = 8
        private const val RADII_TOP_END = 4
        private const val RADII_SIZE = 8
    }
}
