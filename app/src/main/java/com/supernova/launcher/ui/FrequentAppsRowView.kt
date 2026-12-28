package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.view.isNotEmpty
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp

// Horizontal strip of the most-launched apps for the search overlay's
// zero-query state. Icons come from the shared catalog cache; each gets a
// constantState copy because ImageView assigns its own bounds and the cached
// instance is simultaneously drawn at drawer bounds.
class FrequentAppsRowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    init {
        orientation = HORIZONTAL
        val horizontal = dp(12)
        setPadding(horizontal, dp(4), horizontal, dp(4))
    }

    // One cell: apps and search providers both reduce to this. onLongPress,
    // when set, gets the cell (the drawer's rows: menu and drag); it comes
    // before onTap so every caller keeps passing the tap as a trailing lambda.
    // The grid's icon box in px, and how it styles a label.
    class CellLook(val iconSizePx: Int, val styleLabel: (android.widget.TextView) -> Unit)

    class Entry(
        val label: String,
        val icon: Drawable?,
        val onLongPress: ((View) -> Unit)? = null,
        // Nebula: a widget in the drawer dock: its own view in place of the
        // icon and label, as many columns wide as span.
        val content: View? = null,
        val span: Int = 1,
        val onTap: (View) -> Unit
    ) {
        // The app's menu rows a screen reader also gets as actions on it.
        var actions: () -> List<IconAction> = { emptyList() }

        // Nebula: the app's own Hide label (its Edit), as its drawer tile has it.
        var hideLabel: Boolean = false

        // Nebula: handed the cell once it is built, for what a tap and a
        // long-press don't cover (a drawer dock icon's swipes).
        var onBound: ((View) -> Unit)? = null

        // Nebula: a drawer dock entry's key, which its cell is tagged with,
        // and the column it starts in where some lie over each other.
        var key: String? = null
        var column: Int? = null
    }

    fun bind(
        apps: List<LaunchableApp>,
        iconFor: (LaunchableApp) -> Drawable?,
        onTap: (View, LaunchableApp) -> Unit
    ) = bind(apps.map { app -> Entry(app.label, iconFor(app)) { view -> onTap(view, app) } })

    private var providerAlignment: SearchGridAlignment? = null

    internal fun bindProviders(entries: List<Entry>, alignment: SearchGridAlignment? = null) {
        providerAlignment = alignment
        bindIcons(entries, resources.getDimensionPixelSize(R.dimen.search_result_icon))
    }

    // Spread the smaller marks between the grid edges. Give up horizontal
    // padding before shrinking the marks in a narrow window.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val alignment = providerAlignment
        if (alignment != null && isNotEmpty()) {
            val width = MeasureSpec.getSize(widthMeasureSpec)
            val first = getChildAt(0)
            val inset = alignment.inset(this, width)
            val mark = first.layoutParams.height - 2 * first.paddingTop
            val inner = width - 2 * inset
            val gap = (inner - mark * childCount) / (childCount - 1).coerceAtLeast(1)
            val pad = minOf(first.paddingTop, inset, (gap / 2).coerceAtLeast(0))
            val size = minOf(mark + 2 * pad, width / childCount)
            val margin = (inset - pad).coerceAtMost((width - size * childCount) / 2)
            setPadding(margin, paddingTop, margin, paddingBottom)
            val free = width - margin * 2 - size * childCount
            val gaps = (childCount - 1).coerceAtLeast(1)
            for (index in 0 until childCount) {
                val child = getChildAt(index)
                val params = child.layoutParams as LayoutParams
                params.weight = 0f
                params.width = size
                val spacing = if (index == 0) 0 else free * index / gaps - free * (index - 1) / gaps
                params.leftMargin = if (layoutDirection == LAYOUT_DIRECTION_RTL) 0 else spacing
                params.rightMargin = if (layoutDirection == LAYOUT_DIRECTION_RTL) spacing else 0
                child.setPadding(pad, child.paddingTop, pad, child.paddingBottom)
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    fun bind(entries: List<Entry>) {
        providerAlignment = null
        bindIcons(entries, dp(APP_ICON_DP))
    }

    private fun bindIcons(entries: List<Entry>, iconSize: Int) {
        removeAllViews()
        val cellPadding = dp(8)
        entries.take(MAX_ITEMS).forEach { entry ->
            val cell = ImageView(context).apply {
                PressScale.attach(this)
                setPadding(cellPadding, cellPadding, cellPadding, cellPadding)
                // With a shown badge's count, as a drawer tile (#603).
                contentDescription = context.iconDescription(entry.label, false, BadgeDrawable.countOf(entry.icon))
                foreground = context.getDrawable(R.drawable.ripple_icon)
                val icon = entry.icon
                setImageDrawable(
                    icon?.constantState?.newDrawable(resources)?.mutate() ?: icon
                )
                setOnClickListener { entry.onTap(it) }
                entry.onLongPress?.let { onLongPress ->
                    setOnLongClickListener {
                        onLongPress(it)
                        true
                    }
                }
                IconActions.attach(this, entry.actions)
            }
            addView(cell, LayoutParams(0, iconSize + cellPadding * 2, 1f))
        }
    }

    // The feed row: larger icons with labels in fixed cells from the
    // left, up to five, instead of the overlay's icon-only strip.
    // columns > 0 lines the cells up with a grid of that many columns under
    // the row (the drawer, the search window): one cell per column, the
    // grid's icon size, the grid's side padding. A CellLook lets a grid
    // with its own icon scale and label style (the drawer) size and style
    // the row's cells exactly like its tiles.
    fun bindLabeled(
        entries: List<Entry>,
        textColor: Int,
        columns: Int = 0,
        sidePaddingDp: Int = 12,
        look: CellLook? = null
    ) {
        removeAllViews()
        val gridAligned = columns > 0
        // Room above and below, clear of the field or pills over the row and
        // the hairline or pills under it.
        val vertical = dp(LABELED_ROW_VERTICAL_DP)
        setPadding(dp(sidePaddingDp), vertical, dp(sidePaddingDp), vertical)
        val iconSize = look?.iconSizePx ?: dp(if (gridAligned) APP_ICON_DP else LABELED_ICON_DP)
        // Nebula: some of them over each other: each on its own columns.
        if (gridAligned && entries.any { it.column != null }) {
            val layers = ColumnLayers(context, columns)
            entries.forEach { entry ->
                val cell = entry.content?.let { contentCell(it, entry, iconSize) }
                    ?: labeledCell(entry, textColor, iconSize, look)
                layers.addView(cell, ColumnLayers.Cell(entry.column ?: 0, entry.span))
            }
            addView(layers, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            return
        }
        val shown = if (gridAligned) fitting(entries, columns) else entries.take(MAX_LABELED)
        shown.forEach { entry ->
            entry.content?.let { content ->
                val cell = contentCell(content, entry, iconSize)
                addView(cell, LayoutParams(0, LayoutParams.WRAP_CONTENT, entry.span.toFloat()))
                return@forEach
            }
            val cell = labeledCell(entry, textColor, iconSize, look)
            addView(
                cell,
                if (gridAligned) LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                else LayoutParams(dp(LABELED_CELL_DP), LayoutParams.WRAP_CONTENT)
            )
        }
        // Empty columns keep the filled ones at the grid's width.
        if (gridAligned) repeat(columns - shown.sumOf { it.span }) { addView(View(context), LayoutParams(0, 1, 1f)) }
    }

    // The icon over its label, the cell taking the entry's tap and hold.
    private fun labeledCell(entry: Entry, textColor: Int, iconSize: Int, look: CellLook?): LinearLayout {
        val cell = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = android.view.Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(LABELED_CELL_VERTICAL_DP), dp(4), dp(LABELED_CELL_VERTICAL_DP))
            // The icon's shadow falls outside its image view, into this
            // padding (data/ShadowedIconDrawable); clipped, it was cut
            // square at the icon's edges.
            clipChildren = false
            clipToPadding = false
            contentDescription = context.iconDescription(entry.label, false, BadgeDrawable.countOf(entry.icon))
            setTag(R.id.tag_dock_entry, entry.key)
            foreground = context.getDrawable(R.drawable.focus_icon)
            setOnClickListener { entry.onTap(it) }
            entry.onLongPress?.let { onLongPress ->
                setOnLongClickListener {
                    onLongPress(it)
                    true
                }
            }
            IconActions.attach(this, entry.actions)
        }
        entry.onBound?.invoke(cell)
        val icon = TileIconView(context).apply {
            // The drawer tile's id: a drag lifts its picture from it, and
            // a launch opens out of the icon rather than the whole cell.
            id = R.id.appIcon
            PressScale.attachIcon(this)
            val drawable = entry.icon
            setImageDrawable(drawable?.constantState?.newDrawable(resources)?.mutate() ?: drawable)
        }
        cell.addView(icon, LayoutParams(iconSize, iconSize))
        cell.addView(
            FadingTextView(context).apply {
                text = entry.label
                setTextColor(textColor)
                textSize = 12f
                maxLines = 1
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                setPadding(dp(LABEL_SIDE_PADDING_DP), 0, dp(LABEL_SIDE_PADDING_DP), 0)
                look?.styleLabel?.invoke(this)
                if (entry.hideLabel) visibility = View.GONE
            },
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = resources.getDimensionPixelSize(R.dimen.icon_label_gap)
            }
        )
        return cell
    }

    // As many as the columns hold, a wide one counting its span.
    private fun fitting(entries: List<Entry>, columns: Int): List<Entry> {
        var used = 0
        return entries.takeWhile { entry ->
            (used + entry.span <= columns).also { if (it) used += entry.span }
        }
    }

    // A widget's cell: as tall as an icon and its label.
    private fun contentCell(content: View, entry: Entry, iconSize: Int): View {
        (content.parent as? android.view.ViewGroup)?.removeView(content)
        val label = resources.getDimensionPixelSize(R.dimen.icon_label_gap) + dp(WIDGET_LABEL_ROOM_DP)
        val cell = android.widget.FrameLayout(context).apply {
            setPadding(dp(4), dp(6), dp(4), dp(6))
            contentDescription = entry.label
            setTag(R.id.tag_dock_entry, entry.key)
        }
        cell.addView(content, android.widget.FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, iconSize + label))
        return cell
    }


    // Nebula: the room a labeled row keeps over its icons and under its
    // labels, its own and its cells': the drawer dock's preview keeps the
    // same (settings/preview/DrawerDockPreview).
    object Room {
        const val VERTICAL_DP = LABELED_ROW_VERTICAL_DP + LABELED_CELL_VERTICAL_DP
    }

    companion object {
        internal const val MAX_ITEMS = 8
        private const val APP_ICON_DP = 48
        private const val MAX_LABELED = 4
        private const val LABELED_ICON_DP = 56
        private const val LABELED_CELL_DP = 88
        private const val LABELED_ROW_VERTICAL_DP = 12
        private const val LABELED_CELL_VERTICAL_DP = 6
        private const val WIDGET_LABEL_ROOM_DP = 16
        // As item_icon.xml and item_drawer_app.xml give their labels.
        private const val LABEL_SIDE_PADDING_DP = 2
    }
}
