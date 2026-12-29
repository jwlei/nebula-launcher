package com.jwlei.nebula.ui

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.view.isGone
import com.jwlei.nebula.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// An icon's left (or top) edge along one side of the canvas: its centre at
// `center` of `extent`, pulled back in where that would hang its `size` over
// an edge.
internal fun iconOrigin(center: Float, extent: Int, size: Int, anchor: Int = size): Int =
    (center.coerceIn(0f, 1f) * extent - anchor / 2f).roundToInt().coerceIn(0, max(0, extent - size))

// The part of an icon item `height` tall that is centred on its point: the
// icon and its label's first line. Further label lines hang below (#346):
// centring the whole item put a one-line label's icon half a line lower than
// a two-line neighbour's, so icons in a row didn't share a top. A label
// hidden on its own item is laid out unseen and counts as shown (#630).
// Nebula: one that fills its cells is as tall as they are, and hangs its label
// itself (IconTileLayout).
internal fun iconAnchorHeight(item: View, height: Int = item.measuredHeight): Int =
    if ((item as? IconTileLayout)?.fillsCells == true) height else labelAnchorHeight(item, height)

internal fun labelAnchorHeight(item: View, height: Int): Int {
    val label = item.findViewById<TextView>(R.id.label)?.takeIf { !it.isGone }
    val layout = label?.layout ?: return height
    val lines = if (label.maxLines > 0) minOf(layout.lineCount, label.maxLines) else layout.lineCount
    val room = label.measuredHeight - label.compoundPaddingTop - label.compoundPaddingBottom
    return if (lines <= 1) height else height - hangingLabelHeight(room, layout.getLineTop(1), layout.getLineTop(lines))
}

// Only the part of a wrapped label actually measured below line one can
// hang below the anchor. Subtracting a clipped line lowers the icon (#654).
internal fun hangingLabelHeight(room: Int, firstBottom: Int, lastBottom: Int): Int =
    (min(room, lastBottom) - firstBottom).coerceAtLeast(0)

// A widget's left (or top) edge along one side of the canvas: `cell` cells of
// the `count` across `extent`, then `inset` in. Cells are whole pixels, as the
// drop maths (workspacePlacement) and the resize frame count them.
internal fun widgetOrigin(cell: Float, count: Int, extent: Int, inset: Int): Int =
    (cell * cellSize(extent, count)).roundToInt() + inset

// Its width (or height): `span` of those cells, less the inset at both ends.
internal fun widgetSize(span: Float, count: Int, extent: Int, inset: Int): Int =
    max(1, (span * cellSize(extent, count)).roundToInt() - inset * 2)

// One of the `count` whole-pixel cells across `extent`.
internal fun cellSize(extent: Int, count: Int): Int = max(1, extent / max(1, count))

// The box an icon `boxPx` square is drawn at in a `cellW` x `cellH` cell it
// keeps `padPx` of to every edge: its own size wherever that fits, and the
// cell less that padding where it does not, because a dense grid's cells
// are smaller than an icon and neighbours drew over each other. The label
// is not in it and nor is the padding scaled: one icon size is one icon
// size on the home screen, in the dock and in the drawer, labels or no
// labels (#383).
internal fun fittedIconPx(cellW: Int, cellH: Int, boxPx: Int, padPx: Int): Int {
    if (min(cellW, cellH) <= 0 || boxPx <= 0) return boxPx
    return minOf(boxPx, cellW - padPx * 2, cellH - padPx * 2).coerceAtLeast(1)
}

// A workspace page's canvas. Items are placed against the canvas's size at
// every layout rather than the one it had at bind. The canvas can change size
// after the page binds - on a cold start the page binds before the canvas has
// a size at all, and the dock's real height lands after the first layout and
// the pager shrinks by it - and items placed once stayed where the old size
// put them: icons lower than drops land, a bottom-row icon cut off by the
// canvas edge, and widgets sized from the display rather than the canvas.
//
// Icons carry a normalized centre (IconParams) and are laid out on it here,
// at least a cell wide: an icon owns its cell, so its label runs the
// cell's width before it fades out, not just the icon's. An icon that needs
// more room than its cell shrinks into it (IconFit), as the cell's size is
// only known here: a cold start binds the page before the canvas has one.
// Widgets carry their cells
// (WidgetParams), which become their margins and size at every measure, and
// so does the resize frame around one, with no inset.
//
// Laid out, not moved with x/y, so translation is left to the reorder
// preview: a relayout in the middle of a preview doesn't snap a shifted item
// back home.
class WorkspaceCanvas @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    // Nebula: the page's name for a screen reader, "Page 2 of 3". Without
    // one the page had nothing to say and was passed over, and with it the
    // hold that opens edit mode and the page's actions (HomePageActions).
    // Asked for as it is read, so a page added elsewhere is counted.
    var spokenName: (() -> CharSequence)? = null

    override fun onInitializeAccessibilityNodeInfo(info: android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        spokenName?.invoke()?.let { info.contentDescription = it }
    }

    // An icon's tile wraps it tightly, so a corner badge (#250) reaches past
    // the tile's edge, as an icon's shadow nearly does; nothing here may
    // cut it.
    init {
        clipChildren = false
    }

    // True while the page's icons, folders and widgets take no touches of
    // their own (home edit mode, #348): the canvas keeps the whole stream,
    // so a tap is a tap on the page and a long-press lifts it.
    var itemsInert: () -> Boolean = { false }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean =
        itemsInert() || super.onInterceptTouchEvent(ev)

    // Told about the lift of a touch stream the page itself took - a tap on
    // empty space - so the wallpaper can be handed the tap (#379). Fed by the
    // page's touch listener, which only hears those: a stream an icon, folder
    // or widget took never reaches the page, and one the pager took for a
    // page swipe, the drag layer for a drag or the drawer, search, the feed
    // and the home swipes for themselves ends in a cancel, not a lift. That
    // is the reference launcher's rule too: it sends the command from the
    // workspace's own touch listener. Set by the activity, which decides
    // whether the tap goes to the wallpaper at all.
    var onPageTap: (MotionEvent) -> Unit = {}

    // The canvas has a new size, so the cell its icons are fitted into has
    // one too. Surfaces drawn at the size the desktop's icons end up at -
    // a dock that matches the desktop size (#383) - are told, since nothing
    // in the prefs changed. Posted from the measure that found the new size,
    // so a listener can lay views out. Set by the activity when the page
    // binds, so a recycled canvas keeps one listener, not one per bind.
    var onRoomChanged: () -> Unit = {}

    private var roomWidth = 0
    private var roomHeight = 0

    // A one-cell icon's box at the size its bar asks for, the padding it
    // keeps to its cell, and how it sets its parts: the icon to `iconPx`
    // (its own size unless the cell is too small for it) and the label by
    // `cellIconPx`, the grid's one-cell icon in this cell, into
    // `labelRoomPx`, what the icon leaves of the cell. An icon of more cells
    // shrinks as the grid's one-cell icons do and grows its icon into its
    // tile (TileArrangement).
    class IconFit(
        val boxPx: Int,
        val padPx: Int,
        val apply: (iconPx: Int, cellIconPx: Int, labelRoomPx: Int) -> Unit
    )

    // `cols` x `rows` is the grid, which sets the cell an icon widens to and,
    // with a `fit`, shrinks into; 0 leaves it at its own size. One of more
    // cells has WidgetParams (IconTileLayout).
    class IconParams(
        val centerX: Float,
        val centerY: Float,
        val cols: Int = 0,
        val rows: Int = 0,
        val fit: IconFit? = null
    ) : FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) {
        // The size the icon was last drawn at, and the room that left the
        // label.
        var fitIconPx = -1
        var fitLabelRoomPx = -1
    }

    // `spanX` x `spanY` cells of the `cols` x `rows` grid from (`cellX`,
    // `cellY`), inset on every side. Floats so the resize frame can slide
    // itself and the widget between two snaps; a bound widget sits on whole
    // cells. LEFT, not START: cells count from the left in either layout
    // direction, as drops do.
    class WidgetParams(
        cellX: Int,
        cellY: Int,
        spanX: Int,
        spanY: Int,
        val cols: Int,
        val rows: Int,
        // Settable, so a padding being picked can preview on the widget.
        var inset: Int
    ) : FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.LEFT
    ) {
        var cellX = cellX.toFloat()
        var cellY = cellY.toFloat()
        var spanX = spanX.toFloat()
        var spanY = spanY.toFloat()

        // Nebula: the inset above and below, where they differ from the
        // sides' (the Widgets surface's margins, WidgetRoom).
        var insetTop = inset
        var insetBottom = inset

        fun room(side: Int, top: Int = side, bottom: Int = side) {
            inset = side
            insetTop = top
            insetBottom = bottom
        }
    }

    companion object {
        // Nebula: the cells a child of a page is laid out on. An icon of one
        // cell, placed by its centre, is put on its cell first, so the resize
        // frame can take it along as it does a widget. Null for none.
        fun asCells(child: View): WidgetParams? {
            (child.layoutParams as? IconParams)?.takeIf { it.cols > 0 && it.rows > 0 }?.let { icon ->
                child.layoutParams = WidgetParams(0, 0, 1, 1, icon.cols, icon.rows, 0).also {
                    it.cellX = icon.centerX * icon.cols - HALF_CELL
                    it.cellY = icon.centerY * icon.rows - HALF_CELL
                }
            }
            return child.layoutParams as? WidgetParams
        }

        // From a cell's edge to an icon's point, its middle.
        internal const val HALF_CELL = 0.5f
    }

    // The canvas matches its page, so it is always measured at an exact size:
    // the one the widgets' cells are worked out against, before FrameLayout
    // measures and places them.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        fitIcons(width, height)
        for (i in 0 until childCount) {
            val params = getChildAt(i).layoutParams as? WidgetParams ?: continue
            params.leftMargin = widgetOrigin(params.cellX, params.cols, width, params.inset)
            params.topMargin = widgetOrigin(params.cellY, params.rows, height, params.insetTop)
            params.width = widgetSize(params.spanX, params.cols, width, params.inset)
            params.height =
                max(1, widgetSize(params.spanY, params.rows, height, 0) - params.insetTop - params.insetBottom)
            (getChildAt(i) as? IconTileLayout)?.let { fitTile(it, params, width, height) }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val params = child.layoutParams as? IconParams ?: continue
            if (params.cols <= 0 || child.visibility == GONE) continue
            val cell = cellSize(width, params.cols)
            if (child.measuredWidth >= cell) continue
            child.measure(
                MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY),
                getChildMeasureSpec(heightMeasureSpec, paddingTop + paddingBottom, params.height)
            )
        }
    }

    // The page padding the canvas sits in, for the Home screen preview's
    // padding bars (IconFitRoom).
    private fun recordMargins() {
        val margins = layoutParams as? MarginLayoutParams ?: return
        IconFitRoom.desktopMarginHPx = margins.leftMargin
        IconFitRoom.desktopEndsPx = margins.topMargin + margins.bottomMargin
    }

    // A size this canvas has not had before, told to whoever draws at the
    // size the icons end up at (onRoomChanged). Posted, since this runs in
    // the middle of the measure that found it.
    private fun recordRoom(width: Int, height: Int) {
        if (width == roomWidth && height == roomHeight) return
        roomWidth = width
        roomHeight = height
        post { onRoomChanged() }
    }

    // Before the children are measured, so they are measured as they will
    // draw. Nothing while the canvas has no size yet.
    private fun fitIcons(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        IconFitRoom.desktopWidthPx = width
        IconFitRoom.desktopHeightPx = height
        recordMargins()
        recordRoom(width, height)
        for (i in 0 until childCount) {
            val params = getChildAt(i).layoutParams as? IconParams ?: continue
            if (params.cols <= 0 || params.rows <= 0) continue
            fitIcon(params, cellSize(width, params.cols), cellSize(height, params.rows))
        }
    }

    // One icon into its cell: the icon and its padding by the cell's own
    // scale, and the label into what they leave of the block. Nothing when
    // the icon already has that size and that much room.
    private fun fitIcon(params: IconParams, cellW: Int, cellH: Int) {
        val fit = params.fit ?: return
        val fitted = fittedIconPx(cellW, cellH, fit.boxPx, fit.padPx)
        val labelRoom = (cellH - fitted - fit.padPx * 2).coerceAtLeast(0)
        if (fitted == params.fitIconPx && labelRoom == params.fitLabelRoomPx) return
        params.fitIconPx = fitted
        params.fitLabelRoomPx = labelRoom
        fit.apply(fitted, fitted, labelRoom)
    }

    // Nebula: an icon that fills its cells, its parts for the size its
    // params have just come out at.
    private fun fitTile(tile: IconTileLayout, params: WidgetParams, width: Int, height: Int) {
        val fit = tile.getTag(R.id.tag_icon_fit) as? IconFit ?: return
        if (width <= 0 || height <= 0) return
        val cellW = cellSize(width, params.cols)
        val cellH = cellSize(height, params.rows)
        val fitted = fittedIconPx(cellW, cellH, fit.boxPx, fit.padPx)
        tile.arrange(
            TileArrangement.Tile(params.width, params.height, params.spanX, params.spanY, tile.paddingTop),
            TileArrangement.Cell(cellW, cellH, fitted, fit.padPx), fit
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val width = right - left
        val height = bottom - top
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val params = child.layoutParams as? IconParams ?: continue
            if (child.visibility == GONE) continue
            val x = iconOrigin(params.centerX, width, child.measuredWidth)
            val y = iconOrigin(params.centerY, height, child.measuredHeight, iconAnchorHeight(child))
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
        }
    }
}
