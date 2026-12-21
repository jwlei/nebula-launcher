package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import androidx.core.view.doOnLayout
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DockRows
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.backdrop.CastShadow
import com.supernova.launcher.ui.settings.preview.ItemSamples
import com.supernova.launcher.ui.settings.preview.PreviewDockCells
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the Edit sheet's icon preview (AppEditSheet, FolderEditSheet)
// standing as the item does where it is: its icon and name in the middle
// of the wallpaper for the home screen; in a dock, that dock whole on its
// own panel (DockPlate) with the item in its cell among the others, the
// home dock on the wallpaper and the drawer's dock on the drawer's colour.
// Names are in the labels' look there (LabelStyler), or none where that
// place shows no names. The sheet's hidden-label switch then only hides a
// name shown.
object EditPreviewLook {

    // Where the item sits: its names' context and, in a dock, which dock
    // and which of its cells.
    class Place private constructor(
        val labels: LabelContext,
        val dock: SurfaceId? = null,
        // In the home dock: the item's id.
        internal val itemId: String? = null,
        // In the drawer's dock: the entry's key, the tab whose dock it is
        // and the drawer's columns.
        internal val entry: Entry? = null
    ) {
        internal class Entry(val key: String, val tab: String?, val columns: Int)

        companion object {
            val HOME = Place(LabelContext.DESKTOP)

            // A placed item's: in the dock, or on the home screen (a folder's
            // member too, its card not drawn here). None, a drawer app's:
            // as the home screen draws it.
            fun of(item: LauncherItem?): Place =
                if (item?.container == ContainerType.DOCK) Place(LabelContext.DOCK, SurfaceId.DOCK, item.id) else HOME

            fun drawerDock(key: String, tab: String?, columns: Int): Place =
                Place(LabelContext.DRAWER, SurfaceId.DRAWER_DOCK, entry = Entry(key, tab, columns))
        }
    }

    // Another entry of the dock; null for a cell left empty.
    private class Cell(val label: CharSequence, val icon: Drawable?, val span: Int = 1)

    // The dock's rows from the top, and where in them the item is.
    private class Docked(val rows: List<List<Cell?>>, val row: Int, val column: Int)

    // Once, before the preview first renders.
    fun dress(binding: SheetAppEditBinding, viewModel: LauncherViewModel, place: Place) {
        val prefs = viewModel.state.value.prefs
        val context = binding.root.context
        val drawer = place.dock == SurfaceId.DRAWER_DOCK
        val plated = place.dock?.let { DockPlate.dress(binding.previewDock, prefs, it) } == true
        // The drawer's dock lies on the drawer, not on the wallpaper.
        if (drawer) binding.previewCard.wash = Styles.resolve(context, prefs).of(SurfaceId.DRAWER).surface
        // With the Label color over them, as the dock itself has it (DrawerController).
        val dockText = Styles.resolve(context, prefs).of(SurfaceId.DRAWER_DOCK)
            .let { labelColorOn(it.text, it.textPicked, prefs.labelColor) }
        fun style(name: TextView) {
            LabelStyler.apply(name, prefs, onWallpaper = !plated && !drawer, context = place.labels)
            if (drawer) name.setTextColor(dockText)
            if (!shown(prefs, place)) name.visibility = View.GONE
        }
        style(binding.previewLabel)
        val dock = binding.previewDock
        val pad = if (plated) context.dp(PLATE_PAD_DP) else 0
        dock.setPadding(pad, pad, pad, pad)
        // Room for its shadow, where a strong one reaches past the well's
        // own padding: else it ends in a line at the well's edge.
        val reach = place.dock?.takeIf { plated }?.let { CastShadow.painted(dock, prefs, it) }?.reachPx ?: 0f
        val room = (kotlin.math.ceil(reach).toInt() - binding.previewCard.paddingLeft).coerceAtLeast(0)
        (dock.layoutParams as ViewGroup.MarginLayoutParams).setMargins(room, room, room, room)
        docked(binding, viewModel, place)?.let { lay(binding, it, ::style) }
    }

    // The dock's rows in its panel, the item's own slot in its cell.
    private fun lay(binding: SheetAppEditBinding, docked: Docked, style: (TextView) -> Unit) {
        val context = binding.root.context
        val dock = binding.previewDock
        dock.layoutParams = dock.layoutParams.apply { width = ViewGroup.LayoutParams.MATCH_PARENT }
        dock.removeView(binding.previewSlot)
        val icons = mutableListOf(binding.previewIcon)
        val rows = mutableListOf<LinearLayout>()
        docked.rows.forEachIndexed { index, cells ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                clipChildren = false
            }
            cells.forEachIndexed { column, cell ->
                val view = when {
                    index == docked.row && column == docked.column -> binding.previewSlot
                    cell?.icon == null -> Space(context)
                    else -> cell(binding, cell, style).also { icons += it.getChildAt(0) as ImageView }
                }
                row.addView(view, LinearLayout.LayoutParams(0, WRAP, (cell?.span ?: 1).toFloat()))
            }
            rows += row
            dock.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, WRAP))
        }
        // As many columns as the dock has: the icons no wider than a cell.
        val columns = docked.rows.maxOf { cells -> cells.sumOf { it?.span ?: 1 } }.coerceAtLeast(1)
        dock.doOnLayout {
            val room = (dock.width - dock.paddingLeft - dock.paddingRight) / columns - context.dp(CELL_GAP_DP)
            val size = room.coerceAtMost(binding.previewIcon.layoutParams.height).coerceAtLeast(1)
            icons.forEach { icon ->
                icon.layoutParams = icon.layoutParams.apply {
                    width = size
                    height = size
                }
            }
            // A row with nothing in it keeps its height, as the dock's does.
            binding.previewSlot.doOnLayout { slot -> rows.forEach { it.minimumHeight = slot.height } }
        }
    }

    // Another entry's cell, built as the item's own slot is laid out.
    private fun cell(binding: SheetAppEditBinding, cell: Cell, style: (TextView) -> Unit): LinearLayout {
        val context = binding.root.context
        val own = binding.previewIcon.layoutParams
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            // Scenery round the item: a screen reader passes over it.
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            addView(
                ImageView(context).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    // A copy: the cache's own is shared, and this view sizes it.
                    setImageDrawable(cell.icon?.let { it.constantState?.newDrawable(resources)?.mutate() ?: it })
                },
                LinearLayout.LayoutParams(own.width, own.height)
            )
            val name = FadingTextView(context).apply {
                text = cell.label
                gravity = Gravity.CENTER_HORIZONTAL
                maxLines = 1
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, binding.previewLabel.textSize)
            }
            addView(
                name,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, WRAP).apply {
                    topMargin = (binding.previewLabel.layoutParams as ViewGroup.MarginLayoutParams).topMargin
                }
            )
            style(name)
            // A name hidden keeps its line, as the item's own does.
            if (name.visibility != View.GONE && cell.label.isEmpty()) name.visibility = View.INVISIBLE
        }
    }

    // The dock round the item; null on the home screen, or where the item
    // isn't found in its dock (it then stands alone on the dock's panel).
    private fun docked(binding: SheetAppEditBinding, viewModel: LauncherViewModel, place: Place): Docked? {
        val context = binding.root.context
        return place.entry?.let { drawerDocked(context, viewModel, it) }
            ?: place.itemId?.let { homeDocked(context, viewModel, it) }
    }

    private fun drawerDocked(context: Context, viewModel: LauncherViewModel, entry: Place.Entry): Docked? {
        val dock = DrawerExtras.of(viewModel.state.value.prefs).dock
        val cells = PreviewDockCells.of(context, viewModel, dock, entry.tab, entry.columns)?.cells.orEmpty()
        val column = cells.indexOfFirst { it.key == entry.key }
        val spare = (entry.columns - cells.sumOf { it.span }).coerceAtLeast(0)
        val row = cells.map { Cell(it.label, it.icon, it.span) } + List(spare) { null }
        return Docked(listOf(row), 0, column).takeIf { column >= 0 }
    }

    private fun homeDocked(context: Context, viewModel: LauncherViewModel, id: String): Docked? {
        val prefs = viewModel.state.value.prefs
        val items = viewModel.dockItems()
        val own = items.firstOrNull { it.id == id } ?: return null
        val columns = prefs.dockCount.coerceAtLeast(1)
        val perPage = DockRows.perPage(prefs)
        val samples = ItemSamples(context, viewModel)
        val bySlot = items.filter { it.rank / perPage == own.rank / perPage && it.itemType != ItemType.WIDGET }
            .associate { it.rank % perPage to samples.of(it) }
        // Row 0 is the bottom one (DockRows).
        val rows = (DockRows.rows(prefs) - 1 downTo 0).map { row ->
            List(columns) { column -> bySlot[row * columns + column]?.let { (name, icon) -> Cell(name, icon) } }
        }
        val slot = own.rank % perPage
        return Docked(rows, DockRows.rows(prefs) - 1 - slot / columns, slot % columns)
    }

    // Whether the place draws names at all.
    private fun shown(prefs: LauncherPrefs, place: Place): Boolean = when (place.dock) {
        SurfaceId.DOCK -> prefs.dockLabels
        SurfaceId.DRAWER_DOCK -> prefs.drawerLabels && DrawerExtras.of(prefs).dock.labels
        else -> prefs.showLabels
    }

    private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    // Room between the dock's panel and its icons.
    private const val PLATE_PAD_DP = 10

    // Room an icon leaves in its cell, both sides together.
    private const val CELL_GAP_DP = 8
}
