package com.jwlei.nebula.ui

import androidx.core.content.withStyledAttributes
import androidx.core.view.children
import androidx.core.view.doOnAttach
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.AppCatalog
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.IconThread
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.TopRowPins
import com.jwlei.nebula.databinding.ItemDrawerAppBinding
import com.jwlei.nebula.databinding.ItemDrawerAppRowBinding
import kotlin.math.roundToInt

class AppDrawerAdapter(
    private val appCatalog: AppCatalog,
    private val decorateIcon: (Drawable?, LaunchableApp) -> Drawable?,
    private val decorateFolderIcon: (Drawable, FolderEntry) -> Drawable = { icon, _ -> icon },
    private val onClick: (View, LaunchableApp) -> Unit,
    private val onLongPress: (View, LaunchableApp) -> Unit,
    private val onWebSearch: () -> Unit,
    // Tap on one of the "Search with" marks shown when nothing matched.
    private val onChip: (com.jwlei.nebula.search.SearchTarget, String) -> Unit = { _, _ -> },
    private val onFolderClick: (View, FolderEntry) -> Unit = { _, _ -> },
    // A folder long-pressed: its menu, and a drag that puts a copy on the
    // home screen.
    private val onFolderLongPress: (View, FolderEntry) -> Unit = { _, _ -> }
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // An app's menu rows a screen reader also gets as actions (IconActions).
    var appActions: (LaunchableApp) -> List<IconAction> = { emptyList() }

    // A folder's tile was touched or let go of (IconTileLayout.onTouched).
    var onFolderTouched: ((FolderEntry, Boolean) -> Unit)? = null

    // Nebula: what a screen reader says for an app; its name when unset.
    var spokenName: ((LaunchableApp) -> CharSequence)? = null

    enum class DisplayMode { TILE, ROW }

    // A FOLDER-type drawer group rendered as one grid entry. The icon is a
    // FolderIconDrawable built by the host at submit time (never per frame).
    class FolderEntry(
        val group: DrawerGroup,
        val icon: Drawable,
        val members: List<LaunchableApp>
    ) {
        val key: String = "${com.jwlei.nebula.data.NewFolders.ROW}${group.id}"
        val lowerLabel: String = group.name.lowercase()
        val section: String by lazy { LabelSections.of(group.name) }
    }

    init {
        setHasStableIds(true)
    }

    private class Entry(val app: LaunchableApp) {
        val key: String = "${app.userSerial}/${app.packageName}/${app.className}"
        val lowerLabel: String = app.label.lowercase()
        val section: String by lazy { LabelSections.of(app.label) }
    }

    private val stableIds = mutableMapOf<String, Long>()

    override fun getItemId(position: Int): Long = when {
        showWebRow() -> WEB_ROW_ID - position
        // An empty tab's one row stands in for the empty list.
        showEmpty() -> EMPTY_ROW_ID
        else -> stableIds.getOrPut(keyAt(position)) { stableIds.size.toLong() }
    }

    private fun keyAt(position: Int): String = when (val item = displayItems[position]) {
        is Entry -> item.key
        is FolderEntry -> item.key
        is LetterHeading -> item.key
        HeaderItem -> HEADER_KEY
        PrivateHeaderItem -> PRIVATE_HEADER_KEY
        else -> position.toString()
    }

    // The list's first, full-width item while it is not filtering: a view
    // the drawer owns (the recently-opened row and its hairline), so it
    // scrolls away with the apps instead of sitting fixed above them.
    private object HeaderItem

    private var headerView: View? = null

    fun setHeader(view: View?) {
        if (headerView === view) return
        headerView = view
        applyFilter()
    }

    // The private space's section at the end of the list, while the drawer
    // has no tabs to give it one of its own: a full-width header the drawer
    // owns (its lock and buttons), then the space's apps, which the list's
    // name order and fast scroller leave out. Taken in on the next submit.
    private object PrivateHeaderItem

    private var privateHeader: View? = null
    private val privateEntries = mutableListOf<Entry>()

    fun setPrivateSection(header: View?, apps: List<LaunchableApp>) {
        privateHeader = header
        privateEntries.clear()
        if (header != null) apps.mapTo(privateEntries, ::Entry)
    }

    // Where the section's header sits in the list; -1 without one.
    fun privateSectionPosition(): Int = displayItems.indexOf(PrivateHeaderItem)

    private val allEntries = mutableListOf<Entry>()
    private val folderEntries = mutableListOf<FolderEntry>()
    private var foldersFirst = true
    private var order = Order.A_Z

    // How the apps arrive: by label either way, or by something else
    // (install date, launches) where a folder has no place by name.
    enum class Order {
        A_Z, Z_A, UNSORTED;

        companion object {
            fun of(sort: DrawerSort): Order = when (sort) {
                DrawerSort.ALPHA, DrawerSort.CUSTOM -> A_Z
                DrawerSort.ALPHA_REVERSE -> Z_A
                // Already in order, and no letters to scroll by.
                DrawerSort.INSTALL_DATE, DrawerSort.LAST_UPDATED,
                DrawerSort.MOST_USED, DrawerSort.RECENTLY_USED -> UNSORTED
            }
        }
    }

    // What actually renders: FolderEntry and Entry rows interleaved.
    private val displayItems = mutableListOf<Any>()
    private var query = ""
    private var iconScale = 1f
    private var showLabels = true
    private var labelPrefs: com.jwlei.nebula.data.LauncherPrefs? = null

    // Nebula: what the labels stand on, the drawer or Search by index.
    var surface = com.jwlei.nebula.ui.theme.SurfaceId.DRAWER

    private fun styleLabel(label: android.widget.TextView, inGrid: Boolean) {
        val prefs = labelPrefs ?: return
        LabelStyler.apply(label, prefs, onWallpaper = false, LabelContext.DRAWER, inGrid)
        if (surface == com.jwlei.nebula.ui.theme.SurfaceId.DRAWER) return
        // Coloured for the drawer; on another surface, as that one's text.
        val look = com.jwlei.nebula.ui.theme.Styles.resolve(label.context, prefs).of(surface)
        label.setTextColor(labelColorOn(look.text, look.textPicked, prefs.labels.labelColor))
    }

    var displayMode: DisplayMode = DisplayMode.TILE
    // Exact tile width for the paged style; 0 = natural width.
    var cellWidthPx: Int = 0
    // The width a tile gets in the grid, one column's, so a big icon's box
    // can be kept inside it; 0 = unknown, and the box goes unchecked. The
    // controller sets it with the column count, before the rebind that
    // follows.
    var tileWidthPx: Int = 0
    // A grid row's height when the drawer's Rows share out its height (the
    // vertical grid with Rows set); 0 = the tile's own height.
    var tileHeightPx: Int = 0
    // What a tile holds without its padding (measureTile): icon, gap and
    // label as the labels wrap, and with the label on one line. A row
    // shorter than that fits the tile into it (DrawerTileFit); 0 = not
    // measured.
    var tileContentPx: Int = 0
    var tileCompactPx: Int = 0

    // A tile's content height at the current icon size and label style
    // (tileContentPx, then tileCompactPx), taken from the app or folder whose
    // label runs longest, the likeliest to wrap, so both grids can fit their
    // rows before a tab switch; null with neither or no column width yet.
    // Measured without the tile's padding and its minimum height: a tile
    // whose icon the column's width shrank is shorter than that minimum, and
    // a row only has to hold what the tile draws.
    fun measureTile(parent: ViewGroup): IntArray? {
        val longest = longestLabelled()
        val width = tileWidthPx
        if (longest == null || width <= 0) return null
        val binding = ItemDrawerAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        val root = binding.root
        // Measure the unscaled content without applying the previous row's
        // fit or attaching a live folder drawable to the temporary view.
        bindTileLabel(binding, drawnLabel(longest), (longest as? Entry)?.app?.hideLabel == true)
        sizeIcon(root, binding.appIcon, binding.appIcon.layoutParams.width, keepInsideTile = true)
        root.minimumHeight = 0
        root.setPadding(root.paddingLeft, 0, root.paddingRight, 0)
        fun measured(): Int {
            root.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            return root.measuredHeight
        }
        val content = measured()
        LabelStyler.capLines(binding.appLabel, 1)
        return intArrayOf(content, measured())
    }

    // Nebula: so many rows sharing `height` out, 0 rows for the tiles' own
    // height; true when that changed the tiles. An empty tab has none to
    // measure and leaves them as they were: the search window's tiles follow
    // them (tileLook). floored: DrawerTileFit.rowHeight's landscape.
    fun shareRows(parent: ViewGroup, rows: Int, height: Int, floored: Boolean): Boolean {
        val shared = rows > 0 && height > 0
        val empty = shared && measuredFrom == null
        val measured = if (shared && !empty) measureTile(parent) else null
        val content = measured?.get(0) ?: 0
        val compact = measured?.get(1) ?: 0
        val rowHeight = if (measured == null) 0 else DrawerTileFit.rowHeight(height, rows, compact, floored)
        val same = rowHeight == tileHeightPx && content == tileContentPx && compact == tileCompactPx
        if (empty || same) return false
        tileHeightPx = rowHeight
        tileContentPx = content
        tileCompactPx = compact
        notifyItemRangeChanged(0, itemCount)
        return true
    }

    private fun longestLabelled(): Any? = DrawerTileFit.longest(allEntries, folderEntries, ::drawnLabel)

    // A tile's label as it shows: none where it is hidden.
    private fun drawnLabel(item: Any): String = when (item) {
        is Entry -> if (item.app.hideLabel) "" else item.app.label
        is FolderEntry -> item.group.shownLabel
        else -> ""
    }

    // What measureTile's answer hangs on besides the sizes: another tab's
    // longest label may wrap where this one's does not. Null with nothing
    // to measure.
    val measuredFrom: String? get() = longestLabelled()?.let(::drawnLabel)

    // How a grid tile with an `iconPx` icon box sits in its row now.
    private fun tileFit(density: Float, iconPx: Int): DrawerTileFit = DrawerTileFit.of(
        tileHeightPx,
        (TILE_PADDING_V_DP * density).toInt(),
        tileContentPx,
        tileCompactPx,
        iconPx
    )

    // Search uses the same scaled icon box even when rows have automatic height.
    class TileLook(val rowPx: Int, val iconPx: Int, val fit: DrawerTileFit) {
        val drawnIconPx = (iconPx * fit.iconScale).roundToInt().coerceAtLeast(1)
    }

    fun tileLook(
        context: android.content.Context,
        row: Int = tileHeightPx,
        content: Int = tileContentPx,
        compact: Int = tileCompactPx,
        baseDp: Int = TILE_ICON_DP
    ): TileLook {
        val density = context.resources.displayMetrics.density
        val side = (TILE_PADDING_H_DP * density).roundToInt()
        val box = iconBoxPx((baseDp * density).roundToInt(), side, side, keepInsideTile = true)
        val height = if (content > 0) row else 0
        val fit = DrawerTileFit.of(height, context.dp(TILE_PADDING_V_DP), content, compact, box)
        return TileLook(height, box, fit)
    }

    // A grid's spare tiles: RecyclerView keeps five of a kind by default, and
    // a fling through a grid of `columns` brings a whole row of them in at
    // once, so every row past the fifth tile inflated new ones mid-fling.
    // Enough here for a screenful, so a new list (a tab, a search) takes
    // the old one's tiles instead of inflating its own.
    fun sizePool(pool: RecyclerView.RecycledViewPool, columns: Int) {
        val spare = (columns * POOL_ROWS).coerceAtLeast(DEFAULT_POOL)
        pool.setMaxRecycledViews(TYPE_TILE, spare)
        pool.setMaxRecycledViews(TYPE_FOLDER_TILE, columns.coerceAtLeast(DEFAULT_POOL))
    }

    // Inflates a pool's worth of spare tiles while the main thread is idle,
    // one tile at a time. The list's first fling otherwise inflated every
    // row it brought in, five tiles at 2-4ms each, and dropped frames all
    // the way down; and the first open after the process started inflated a
    // whole screenful on the tap (#277).
    fun prefillPool(list: RecyclerView, columns: Int) {
        val pool = list.recycledViewPool
        val target = columns * POOL_ROWS
        list.doOnAttach {
            android.os.Looper.myQueue().addIdleHandler {
                val more = list.isAttachedToWindow && pool.getRecycledViewCount(TYPE_TILE) < target
                if (more) pool.putRecycledView(createViewHolder(list, TYPE_TILE))
                more && pool.getRecycledViewCount(TYPE_TILE) < target
            }
        }
    }

    // One spare tile into `list`'s pool, inflated now, unless it already
    // holds `target`. True while it still holds fewer. The paged drawer
    // stocks its spare pages this way, a tile per idle moment (#340). A
    // full pool (sizePool's cap) ends it too.
    fun stockTile(list: RecyclerView, target: Int): Boolean {
        val pool = list.recycledViewPool
        val had = pool.getRecycledViewCount(TYPE_TILE)
        if (had >= target) return false
        pool.putRecycledView(createViewHolder(list, TYPE_TILE))
        val has = pool.getRecycledViewCount(TYPE_TILE)
        return has > had && has < target
    }

    // True when something a tile draws changed.
    fun setDisplay(
        iconScale: Float,
        showLabels: Boolean,
        stored: com.jwlei.nebula.data.LauncherPrefs? = null
    ): Boolean {
        val prefs = stored
        val labelStyleChanged = prefs != null && (
            labelPrefs?.labels?.labelSize != prefs.labels.labelSize ||
                labelPrefs?.labels?.labelColor != prefs.labels.labelColor ||
                labelPrefs?.labels?.labelShadow != prefs.labels.labelShadow ||
                labelPrefs?.labels?.labelShadowColor != prefs.labels.labelShadowColor ||
                labelPrefs?.labels?.labelShadowStrength != prefs.labels.labelShadowStrength ||
                labelPrefs?.labels?.labelFont != prefs.labels.labelFont ||
                labelPrefs?.search?.searchWeb != prefs.search.searchWeb ||
                labelPrefs?.labels?.labelSingleLine != prefs.labels.labelSingleLine ||
                labelPrefs?.let { LabelStyler.evenRows(LabelContext.DRAWER, it) } !=
                LabelStyler.evenRows(LabelContext.DRAWER, prefs) ||
                labelPrefs?.labels?.labelConfig != prefs.labels.labelConfig ||
                // The drawer surface's text color, picked or with no label
                // color set, is the labels'.
                labelPrefs?.colors?.styleConfig != prefs.colors.styleConfig ||
                labelPrefs?.colors?.paletteSource != prefs.colors.paletteSource ||
                labelPrefs?.colors?.paletteSeed != prefs.colors.paletteSeed
            )
        // Drawer icons carry badges too - the activity hands the adapter a
        // decorateIcon that applies them - so a badge setting changing has to
        // rebind here, exactly like a label setting. Nothing did this before:
        // the badge collector's rebuild-on-every-onStart happened to cover it.
        val badgeStyleChanged = prefs != null && (
            labelPrefs?.badge?.badges != prefs.badge.badges ||
                labelPrefs?.badge?.badgeStyle != prefs.badge.badgeStyle ||
                labelPrefs?.badge?.badgeApps != prefs.badge.badgeApps ||
                labelPrefs?.badge?.badgeColor != prefs.badge.badgeColor ||
                labelPrefs?.badge?.badgePosition != prefs.badge.badgePosition ||
                labelPrefs?.badge?.badgeScale != prefs.badge.badgeScale ||
                labelPrefs?.badge?.badgeTextColor != prefs.badge.badgeTextColor ||
                labelPrefs?.badge?.badgeCornerRadius != prefs.badge.badgeCornerRadius ||
                labelPrefs?.badge?.badgeOutline != prefs.badge.badgeOutline ||
                labelPrefs?.badge?.badgeOnCorner != prefs.badge.badgeOnCorner ||
                labelPrefs?.folders?.folderBadges != prefs.folders.folderBadges
            )
        if (this.iconScale == iconScale && this.showLabels == showLabels &&
            !labelStyleChanged && !badgeStyleChanged
        ) {
            return false
        }
        this.iconScale = iconScale
        this.showLabels = showLabels
        if (prefs != null) labelPrefs = prefs
        if (displayItems.isNotEmpty()) notifyDataSetChanged()
        return true
    }

    // Nebula: the tab's own order (DrawerExtras.orders), as row keys, or
    // null to keep the sort's. Rows it doesn't name follow it, in the
    // sort's order: an app installed since goes at the end. Set before submit.
    var customOrder: List<String>? = null

    // Nebula: the apps the list leaves out while no search filters it, by
    // their keys: pinned ones, in the favorites row alone (TopRowPins.leftOut).
    // A search still finds them. Set before submit.
    var leftOut: Set<String> = emptySet()

    private fun listed(): List<Entry> =
        TopRowPins.listed(allEntries, leftOut, folders = folderEntries.isNotEmpty(), Entry::key)

    // A drag's new order of the rows, with the places of those left out.
    fun wholeOrder(keys: List<String>): List<String> = TopRowPins.orderWith(
        leftOut, keys, before = customOrder?.takeIf { it.isNotEmpty() } ?: allEntries.map(Entry::key)
    )

    // Nebula: how the list goes by its letters (DrawerLetterList); null
    // where it doesn't, as in Search by index. Set before submit.
    internal var letterList: DrawerLetterList? = null
    private val letterReads = DrawerLetterList.Reads(::labelOf, ::sectionOf, ::appsOf)

    // The list's columns: the rows that go first under a letter are so many
    // apps wide, so the list is arranged again when they change.
    var columns: Int = 1
        set(value) {
            if (field == value) return
            field = value
            if (headed) applyFilter(replace = true)
        }

    // The list as last arranged by its letters, while no search filters it.
    private var letterRows: DrawerLetterList.Rows? = null

    private fun arrangeByLetter(): List<Any>? {
        letterRows = letterList?.rows(listed(), folderEntries, letterReads, columns)
        return letterRows?.items
    }

    // Whether a letter's rest begins there, after the rows that go first.
    fun isRestAt(position: Int): Boolean =
        query.isBlank() && displayItems.getOrNull(position)?.let { letterRows?.restStarts?.contains(it) } == true

    // Its headings show, so every row has the place its letter gives it.
    val headed: Boolean get() = letterList?.headed == true

    fun isLetterAt(position: Int): Boolean = displayItems.getOrNull(position) is LetterHeading

    private fun appsOf(item: Any): List<LaunchableApp> = when (item) {
        is Entry -> listOf(item.app)
        is FolderEntry -> item.members
        else -> emptyList()
    }

    // The keys of the rows as shown: what a drag's new order is written as.
    fun shownKeys(): List<String> = displayItems.filter { it is Entry || it is FolderEntry }.map(::keyOf)

    // A row moved while a drag carries it: from and to are adapter positions.
    fun moveShown(from: Int, to: Int) {
        if (from == to || from !in displayItems.indices || to !in displayItems.indices) return
        displayItems.add(to, displayItems.removeAt(from))
        notifyItemMoved(from, to)
    }

    // An app's row put in or taken out by a drag (DrawerReorderDrag): one
    // held over another tab shows in that tab's list until it is let go.
    fun insertShown(app: LaunchableApp, at: Int) {
        val position = at.coerceIn(0, displayItems.size)
        displayItems.add(position, Entry(app))
        notifyItemInserted(position)
    }

    // The key an app's row has, in the list or not.
    fun keyOf(app: LaunchableApp): String = Entry(app).key

    fun removeShown(key: String) {
        val position = displayItems.indexOfFirst { (it is Entry || it is FolderEntry) && keyOf(it) == key }
        if (position < 0) return
        displayItems.removeAt(position)
        notifyItemRemoved(position)
    }

    // The row at an adapter position: its key, and whether it is a folder.
    fun itemKeyAt(position: Int): String? = displayItems.getOrNull(position)
        ?.takeIf { it is Entry || it is FolderEntry }?.let(::keyOf)

    fun isFolderAt(position: Int): Boolean = displayItems.getOrNull(position) is FolderEntry

    fun folderAt(position: Int): DrawerGroup? = (displayItems.getOrNull(position) as? FolderEntry)?.group

    fun appAt(position: Int): LaunchableApp? = (displayItems.getOrNull(position) as? Entry)?.app

    fun submit(
        apps: List<LaunchableApp>,
        folders: List<FolderEntry> = emptyList(),
        foldersFirst: Boolean = true,
        order: Order = Order.A_Z,
        // Another tab's list: a diff against the old one finds nothing to
        // keep and only costs time (#278).
        replace: Boolean = false
    ) {
        allEntries.clear()
        apps.mapTo(allEntries, ::Entry)
        folderEntries.clear()
        folderEntries.addAll(folders)
        this.foldersFirst = foldersFirst
        this.order = order
        applyFilter(replace)
    }

    // The flat, filtered list the paged style cuts its pages from.
    // Nebula: nor has a page room for a letter, which the list still has as
    // the style changes.
    fun items(): List<Any> = displayItems.filter { it !== HeaderItem && it !is LetterHeading }

    // Nebula: some rows drawn again where they are: a press on one holds.
    // wanted: by its item, as items() has them.
    fun redraw(wanted: (Any) -> Boolean) =
        displayItems.forEachIndexed { index, item -> if (wanted(item)) notifyItemChanged(index, REDRAW) }

    // Nebula: whether nothing but the list's header stands before it.
    fun isFirstRow(position: Int): Boolean = position == 1 && displayItems.firstOrNull() === HeaderItem

    // Paged mode: a page is an exact slice of items(), already ordered and
    // filtered, so it bypasses submit()/applyFilter() entirely.
    // Nebula: row: the favorites row, in the first page.
    fun submitPage(items: List<Any>, row: PageRow? = null) {
        pageRow = row
        displayItems.clear()
        displayItems.addAll(items)
        if (row?.atFoot == true) displayItems.add(FootItem) else if (row != null) displayItems.add(0, HeaderItem)
        notifyDataSetChanged()
    }

    // Nebula: the favorites row as a page's own, heightPx tall: over its apps,
    // or at its foot (DrawerLayoutManager.foot). There is one such view, and with two pages
    // looping round the first one is on both sides of the other: it stays with
    // the page in sight, until that one is turned to (claimPageRow).
    class PageRow(val view: View, val heightPx: Int, val atFoot: Boolean)

    private object FootItem

    private var pageRow: PageRow? = null

    fun isFootAt(position: Int): Boolean = displayItems.getOrNull(position) === FootItem

    // list: the page's.
    fun claimPageRow(list: RecyclerView) {
        val row = pageRow ?: return
        list.children.map(list::getChildViewHolder).filterIsInstance<ListHeaderHolder>().forEach { it.bind(row.view) }
    }

    fun filter(query: String) {
        this.query = query.trim().lowercase()
        applyFilter()
    }

    // The apps and folders with no search: folders first, after the apps,
    // or among them by name.
    private fun unfiltered(): List<Any> = arrangeByLetter() ?: when {
        folderEntries.isEmpty() -> listed()
        foldersFirst -> folderEntries + listed()
        // Not first, and no name order to put them in: after the apps.
        order == Order.UNSORTED -> listed() + folderEntries
        else -> mergeByLabel(listed(), folderEntries, order == Order.Z_A, ::labelOf)
    }

    // Nebula: the order a drag left (DrawerReorderDrag), over the sort's;
    // anything new since goes after, in the sort's order.
    private fun arrangeCustom() {
        val order = customOrder?.takeIf { it.isNotEmpty() } ?: return
        val rank = order.withIndex().associate { (index, key) -> key to index }
        val arranged = displayItems.sortedBy { rank[keyOf(it)] ?: Int.MAX_VALUE }
        displayItems.clear()
        displayItems.addAll(arranged)
    }

    private fun applyFilter(replace: Boolean = false) {
        val oldItems = displayItems.toList()
        displayItems.clear()
        if (query.isBlank()) {
            displayItems.addAll(unfiltered())
        } else {
            // Search shows apps only; folder contents are reachable by name.
            displayItems.addAll(com.jwlei.nebula.search.AppMatcher.filter(allEntries, query) { it.lowerLabel })
        }
        if (query.isBlank()) arrangeCustom()
        if (query.isBlank() && headerView != null && displayItems.isNotEmpty()) {
            displayItems.add(0, HeaderItem)
        }
        if (query.isBlank() && privateHeader != null) {
            displayItems.add(PrivateHeaderItem)
            displayItems.addAll(privateEntries)
        }
        // Diff so a keystroke rebinds only the rows that changed. An empty
        // list shows rows of its own instead (the web rows, or an empty tab's
        // message), which the diff doesn't see; fall back to a full refresh
        // there, which also rebinds an empty tab's action for the new tab.
        if (replace || oldItems.isEmpty() || displayItems.isEmpty()) {
            notifyDataSetChanged()
            return
        }
        val newItems = displayItems
        androidx.recyclerview.widget.DiffUtil.calculateDiff(
            object : androidx.recyclerview.widget.DiffUtil.Callback() {
                override fun getOldListSize(): Int = oldItems.size
                override fun getNewListSize(): Int = newItems.size
                override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean =
                    keyOf(oldItems[oldPos]) == keyOf(newItems[newPos])

                override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean {
                    val old = oldItems[oldPos]
                    val new = newItems[newPos]
                    // Folder rows always rebind: their composed icon is a
                    // fresh drawable each submit and rebinding is cheap.
                    if (old is FolderEntry || new is FolderEntry) return false
                    return if (old is LetterHeading) old == new else (old as? Entry)?.app == (new as? Entry)?.app
                }
            }
        ).dispatchUpdatesTo(this)
    }

    private fun keyOf(item: Any): String = when (item) {
        is Entry -> item.key
        is FolderEntry -> item.key
        is LetterHeading -> item.key
        HeaderItem -> HEADER_KEY
        PrivateHeaderItem -> PRIVATE_HEADER_KEY
        else -> ""
    }

    fun firstVisibleApp(): LaunchableApp? =
        displayItems.firstNotNullOfOrNull { (it as? Entry)?.app }

    // The fast scrollbar's letters: where each one starts in the name-sorted
    // run. Folders shown first sit outside the name order, so they don't
    // count - a folder called Travel at the top would otherwise open T there.
    // None for a list not sorted by name.
    // Nebula: under headings they are where those are, in any sort, and the
    // folders on top and the private space have a mark (DrawerLetterList).
    internal fun fastScrollSections(): List<FastScrollMath.Section> {
        val atHeadings = headed && query.isBlank()
        if (order == Order.UNSORTED && !atHeadings) return emptyList()
        val privateStart = privateSectionPosition().takeIf { it >= 0 } ?: displayItems.size
        val initials = displayItems.withIndex()
            .filter { (index, _) -> index < privateStart }
            .filter { (_, item) ->
                if (atHeadings) item is LetterHeading && item.mark == null
                else item is Entry || (item is FolderEntry && !foldersFirst && letterList?.foldersLast != true)
            }
            .map { (index, item) -> index to sectionOf(item) }
        val sections = FastScrollMath.sections(initials)
        val firstFolder = displayItems.indexOfFirst { it is FolderEntry }
        val firstNew = displayItems.indexOfFirst { it is LetterHeading && it.mark == SectionMark.NEW }
        return letterList?.marked(sections, firstFolder, privateSectionPosition(), firstNew) ?: sections
    }

    // Nebula: the sections, by label, that list one of these apps (by key).
    internal fun sectionsWith(apps: Set<String>): Set<String> {
        if (apps.isEmpty()) return emptySet()
        val at = displayItems.indices.filter { (displayItems[it] as? Entry)?.key in apps }
        return if (at.isEmpty()) emptySet() else FastScrollMath.holding(at, fastScrollSections())
    }

    private fun sectionOf(item: Any): String = when (item) {
        is Entry -> item.section
        is FolderEntry -> item.section
        is LetterHeading -> item.letter
        else -> "#"
    }

    private fun labelOf(item: Any): String = when (item) {
        is Entry -> item.lowerLabel
        is FolderEntry -> item.lowerLabel
        else -> ""
    }

    private fun showWebRow(): Boolean = query.isNotBlank() && displayItems.isEmpty()

    // Nothing matched: the rows the search window ends every query with. A
    // web engine other than Google (the only one with a mark) keeps its own
    // row above the "Search with" header and the provider marks; with every
    // provider off the engine row stands alone.
    private fun footerTypes(): List<Int> {
        val prefs = labelPrefs
        // Nebula: web search off, so only that nothing was found.
        if (prefs?.search?.searchWeb == false) return listOf(TYPE_NO_MATCHES)
        val marks = SearchMarks.hasProviders(prefs)
        val engine = prefs?.search?.searchWebProvider ?: com.jwlei.nebula.search.WebProvider.GOOGLE
        return buildList {
            if (!marks || engine != com.jwlei.nebula.search.WebProvider.GOOGLE) add(TYPE_WEB_ROW)
            if (marks) {
                add(TYPE_MARKS_HEADER)
                add(TYPE_WEB)
            }
        }
    }

    // A tab with nothing in it: what to say, and the way to fill it. Null
    // leaves an empty list empty (the All tab, a search).
    // messageColor: the drawer's own text colour, null for the theme's;
    // actionColor: the drawer's accent for the button, null for the theme's.
    class EmptyState(
        val message: CharSequence,
        val actionLabel: CharSequence,
        val messageColor: Int? = null,
        val actionColor: Int? = null,
        val onAction: () -> Unit
    )

    var emptyState: EmptyState? = null

    private fun showEmpty(): Boolean = query.isBlank() && displayItems.isEmpty() && emptyState != null

    override fun getItemCount(): Int = when {
        showWebRow() -> footerTypes().size
        showEmpty() -> 1
        else -> displayItems.size
    }

    // Both empty-state rows run the width of the grid; everything else is one
    // cell. The layout manager asks through this.
    fun spanSizeAt(position: Int, spanCount: Int): Int =
        if (showWebRow() || showEmpty() || isHeaderAt(position)) spanCount else 1

    private fun isHeaderAt(position: Int): Boolean =
        displayItems.getOrNull(position).let {
            it === HeaderItem || it === FootItem || it === PrivateHeaderItem || it is LetterHeading
        }

    override fun getItemViewType(position: Int): Int = when {
        showWebRow() -> footerTypes()[position]
        showEmpty() -> TYPE_EMPTY
        displayItems[position] === HeaderItem || displayItems[position] === FootItem -> TYPE_LIST_HEADER
        displayItems[position] === PrivateHeaderItem -> TYPE_PRIVATE_HEADER
        displayItems[position] is LetterHeading -> TYPE_LETTER
        displayItems[position] is FolderEntry ->
            if (displayMode == DisplayMode.ROW) TYPE_FOLDER_ROW else TYPE_FOLDER_TILE
        displayMode == DisplayMode.ROW -> TYPE_ROW
        else -> TYPE_TILE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_ROW -> RowHolder(rowBinding(inflater, parent))
            TYPE_MARKS_HEADER, TYPE_NO_MATCHES -> HeaderHolder(
                android.widget.TextView(parent.context).apply {
                    setText(if (viewType == TYPE_NO_MATCHES) R.string.search_no_matches else R.string.search_with)
                    setTextColor(parent.context.getColor(R.color.textSecondary))
                    val pad = (16 * resources.displayMetrics.density).toInt()
                    setPadding(pad, pad, pad, pad / 2)
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    SpokenRole.heading(this)
                }
            )
            TYPE_WEB -> MarksHolder(SearchMarksView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            })
            TYPE_WEB_ROW -> WebRowHolder(
                com.jwlei.nebula.databinding.ItemSearchRowBinding.inflate(inflater, parent, false)
            )
            TYPE_LIST_HEADER, TYPE_PRIVATE_HEADER -> ListHeaderHolder(
                android.widget.FrameLayout(parent.context).apply {
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
            )
            TYPE_EMPTY, TYPE_LETTER -> textHolder(parent.context, viewType)
            TYPE_FOLDER_TILE -> FolderTileHolder(tileBinding(inflater, parent))
            TYPE_FOLDER_ROW -> FolderRowHolder(rowBinding(inflater, parent))
            else -> TileHolder(tileBinding(inflater, parent))
        }
    }

    private fun textHolder(context: android.content.Context, viewType: Int): RecyclerView.ViewHolder =
        if (viewType == TYPE_LETTER) LetterHeadingHolder(context) else EmptyHolder(context)

    private fun tileBinding(inflater: LayoutInflater, parent: ViewGroup) =
        ItemDrawerAppBinding.inflate(inflater, parent, false).also { PressScale.attachIcon(it.appIcon) }

    private fun rowBinding(inflater: LayoutInflater, parent: ViewGroup) =
        ItemDrawerAppRowBinding.inflate(inflater, parent, false).also { PressScale.attachIcon(it.appIcon) }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is TileHolder -> holder.bind((displayItems[position] as Entry).app)
            is RowHolder -> holder.bind((displayItems[position] as Entry).app)
            is FolderTileHolder -> holder.bind(displayItems[position] as FolderEntry)
            is FolderRowHolder -> holder.bind(displayItems[position] as FolderEntry)
            is MarksHolder -> holder.bind()
            is WebRowHolder -> holder.bind()
            is HeaderHolder -> Unit
            is ListHeaderHolder -> bindHeader(holder, displayItems[position])
            is LetterHeadingHolder -> labelPrefs?.let { holder.bind(displayItems[position] as LetterHeading, it) }
            is EmptyHolder -> emptyState?.let(holder::bind)
        }
    }

    // The icon scale rides in the icon's box rather than in scaleX/scaleY,
    // as it does on the desktop and in the dock: a scaled icon drew out past
    // its box, where the tile's padding cut it square and the label, drawn
    // after it, covered its bottom. A sized box makes the tile measure what
    // it draws, so the label sits below the icon at any size. A tile's box
    // also stays inside the tile, as a dock icon's stays inside its slot, so
    // a grid set denser than its icons fit shrinks them instead of clipping
    // them. basePx is the box the layout declares.
    private fun sizeIcon(root: View, icon: View, basePx: Int, keepInsideTile: Boolean) {
        val box = iconBoxPx(basePx, root.paddingLeft, root.paddingRight, keepInsideTile)
        val params = icon.layoutParams
        if (params.width == box && params.height == box) return
        params.width = box
        params.height = box
        icon.layoutParams = params
    }

    private fun iconBoxPx(basePx: Int, paddingLeft: Int, paddingRight: Int, keepInsideTile: Boolean): Int {
        val box = (basePx * iconScale).toInt()
        val room = tileWidthPx - paddingLeft - paddingRight
        return if (keepInsideTile && tileWidthPx > 0 && room > 0) box.coerceAtMost(room) else box
    }

    private fun applyTileWidth(root: View) {
        if (cellWidthPx > 0 && root.layoutParams.width != cellWidthPx) {
            root.layoutParams = root.layoutParams.apply { width = cellWidthPx }
        } else if (cellWidthPx == 0 && root.layoutParams.width != ViewGroup.LayoutParams.MATCH_PARENT) {
            root.layoutParams = root.layoutParams.apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
            }
        }
    }

    // A row taller than its tile keeps the icon and label in its middle; a
    // shorter one fits the tile into it (DrawerTileFit). Runs after the
    // label is styled.
    private fun applyTileFit(tile: ItemDrawerAppBinding, baseIconPx: Int) {
        val root = tile.root
        val box = iconBoxPx(baseIconPx, root.paddingLeft, root.paddingRight, keepInsideTile = true)
        DrawerTileFit.apply(tile, tileHeightPx, box, tileFit(root.resources.displayMetrics.density, box))
    }

    private fun bindHeader(holder: ListHeaderHolder, item: Any) {
        val row = pageRow
        when {
            row != null -> holder.bindPageRow(row)
            item === PrivateHeaderItem -> holder.bind(privateHeader)
            else -> holder.bind(headerView)
        }
    }

    // Hosts the drawer's header view; there is one such view, so a rebind
    // (or a second holder) simply takes it over.
    private class ListHeaderHolder(private val container: android.widget.FrameLayout) :
        RecyclerView.ViewHolder(container) {
        fun bind(view: View?) {
            if (view == null || view.parent === container) return
            (view.parent as? ViewGroup)?.removeView(view)
            container.removeAllViews()
            container.addView(view)
        }

        // Nebula: the page keeps its room for the row while another has it.
        fun bindPageRow(row: PageRow) {
            container.minimumHeight = row.heightPx
            if ((row.view.parent as? View)?.isAttachedToWindow != true) bind(row.view)
        }
    }

    // A bind never renders an icon: a cached one shows at once, a missing one
    // renders on the icon thread and lands when ready. Rendering on the bind
    // stalled a drawer opened soon after the launcher's process started -
    // overnight, say - for every visible tile's icon, seconds on a dense
    // grid (#277). Until then the view keeps the app's previous icon (an
    // icon setting changed) or shows none (recycled from another app).
    // `row` is the tile or row the icon is in: it is described by the app's
    // name and the shown badge's count (IconDescriptions).
    private fun bindIcon(view: android.widget.ImageView, app: LaunchableApp, row: View) {
        val key = "${app.userSerial}/${app.packageName}/${app.className}"
        describeApp(row, app, icon = null)
        val cached = appCatalog.cachedIcon(app)
        if (cached != null) {
            view.setTag(R.id.tag_icon_app, key)
            view.setImageDrawable(decorateIcon(cached, app))
            describeApp(row, app, view.drawable)
            return
        }
        if (view.getTag(R.id.tag_icon_app) != key) view.setImageDrawable(null)
        view.setTag(R.id.tag_icon_app, key)
        IconThread.render(appCatalog, app) { icon ->
            // The cache wins over a render that an icon change has since
            // evicted and redrawn.
            if (view.getTag(R.id.tag_icon_app) == key) {
                view.setImageDrawable(decorateIcon(appCatalog.cachedIcon(app) ?: icon, app))
                describeApp(row, app, view.drawable)
            }
        }
    }

    // Nebula: as spokenName has it, which says "hidden" and "paused" too and
    // counts the badge itself, as a mark drawn over the icon hides its count.
    private fun describeApp(row: View, app: LaunchableApp, icon: Drawable?) {
        val spoken = spokenName?.invoke(app)
        if (spoken != null) row.contentDescription = spoken else row.describeIcon(app.label, folder = false, icon)
    }

    private fun bindTileLabel(binding: ItemDrawerAppBinding, label: String, hidden: Boolean = false) {
        binding.appLabel.text = label
        styleLabel(binding.appLabel, inGrid = true)
        binding.appLabel.visibility = if (showLabels && !hidden) View.VISIBLE else View.GONE
    }

    inner class TileHolder(private val binding: ItemDrawerAppBinding) : RecyclerView.ViewHolder(binding.root) {
        private val baseIconPx = binding.appIcon.layoutParams.width

        fun bind(app: LaunchableApp) {
            applyTileWidth(binding.root)
            bindTileLabel(binding, app.label, app.hideLabel)
            binding.appIcon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            applyTileFit(binding, baseIconPx)
            bindIcon(binding.appIcon, app, binding.root)
            binding.root.setOnClickListener { onClick(it, app) }
            binding.root.setOnLongClickListener {
                onLongPress(it, app)
                true
            }
            IconActions.attach(binding.root) { appActions(app) }
        }
    }

    inner class RowHolder(private val binding: ItemDrawerAppRowBinding) : RecyclerView.ViewHolder(binding.root) {
        private val baseIconPx = binding.appIcon.layoutParams.width

        fun bind(app: LaunchableApp) {
            binding.appLabel.text = app.label
            styleLabel(binding.appLabel, inGrid = false)
            binding.appIcon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            sizeIcon(binding.root, binding.appIcon, baseIconPx, keepInsideTile = false)
            bindIcon(binding.appIcon, app, binding.root)
            binding.root.setOnClickListener { onClick(it, app) }
            binding.root.setOnLongClickListener {
                onLongPress(it, app)
                true
            }
            IconActions.attach(binding.root) { appActions(app) }
        }
    }

    inner class FolderTileHolder(private val binding: ItemDrawerAppBinding) : RecyclerView.ViewHolder(binding.root) {
        private val baseIconPx = binding.appIcon.layoutParams.width

        fun bind(folder: FolderEntry) {
            applyTileWidth(binding.root)
            bindTileLabel(binding, folder.group.shownLabel)
            binding.appIcon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            applyTileFit(binding, baseIconPx)
            binding.appIcon.setImageDrawable(decorateFolderIcon(folder.icon, folder))
            // Announced as workspace folders are ("Games, folder"), with the
            // shown badge's count.
            binding.root.describeIcon(folder.group.name, folder = true, icon = binding.appIcon.drawable)
            binding.root.onTouched = { down -> onFolderTouched?.invoke(folder, down) }
            binding.root.setOnClickListener { onFolderClick(it, folder) }
            binding.root.setOnLongClickListener {
                onFolderLongPress(it, folder)
                true
            }
        }
    }

    inner class FolderRowHolder(private val binding: ItemDrawerAppRowBinding) : RecyclerView.ViewHolder(binding.root) {
        private val baseIconPx = binding.appIcon.layoutParams.width

        fun bind(folder: FolderEntry) {
            binding.appLabel.text = folder.group.name
            styleLabel(binding.appLabel, inGrid = false)
            binding.appIcon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            sizeIcon(binding.root, binding.appIcon, baseIconPx, keepInsideTile = false)
            binding.appIcon.setImageDrawable(decorateFolderIcon(folder.icon, folder))
            // A list row says "folder" too, as a grid tile does (#602).
            binding.root.describeIcon(folder.group.name, folder = true, icon = binding.appIcon.drawable)
            binding.root.onTouched = { down -> onFolderTouched?.invoke(folder, down) }
            binding.root.setOnClickListener { onFolderClick(it, folder) }
            binding.root.setOnLongClickListener {
                onFolderLongPress(it, folder)
                true
            }
        }
    }

    class HeaderHolder(view: View) : RecyclerView.ViewHolder(view)

    // The empty tab's line and its button, centred in the list.
    class EmptyHolder(context: android.content.Context) : RecyclerView.ViewHolder(
        android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER_HORIZONTAL
            val pad = (EMPTY_PAD_DP * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            addView(android.widget.TextView(context).apply {
                setTextColor(context.getColor(R.color.textSecondary))
                gravity = android.view.Gravity.CENTER
            })
            // A text button in the accent, as dialogs' are.
            addView(android.widget.TextView(context).apply {
                setTextColor(com.jwlei.nebula.ui.theme.CustomAccent.of(this))
                textSize = EMPTY_BUTTON_SP
                typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
                gravity = android.view.Gravity.CENTER
                minHeight = (EMPTY_BUTTON_MIN_DP * resources.displayMetrics.density).toInt()
                val side = (EMPTY_BUTTON_PAD_DP * resources.displayMetrics.density).toInt()
                setPadding(side, 0, side, 0)
                context.withStyledAttributes(attrs = intArrayOf(android.R.attr.selectableItemBackground)) {
                    background = getDrawable(0)
                }
                isClickable = true
                SpokenRole.button(this)
            })
        }
    ) {
        fun bind(state: EmptyState) {
            val box = itemView as android.widget.LinearLayout
            (box.getChildAt(0) as android.widget.TextView).apply {
                text = state.message
                setTextColor(state.messageColor ?: context.getColor(R.color.textSecondary))
            }
            (box.getChildAt(1) as android.widget.TextView).apply {
                text = state.actionLabel
                setTextColor(state.actionColor ?: com.jwlei.nebula.ui.theme.CustomAccent.of(this))
                setOnClickListener { state.onAction() }
            }
        }
    }

    // "Search <engine> for “query”", as the search window words it.
    inner class WebRowHolder(
        private val binding: com.jwlei.nebula.databinding.ItemSearchRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind() {
            val context = binding.root.context
            val engine = com.jwlei.nebula.search.WebEngine.of(labelPrefs)
            val color = context.getColor(R.color.textPrimary)
            binding.resultIcon.setImageResource(R.drawable.ic_search)
            androidx.core.widget.ImageViewCompat.setImageTintList(
                binding.resultIcon, android.content.res.ColorStateList.valueOf(color)
            )
            binding.resultLabel.text = context.getString(R.string.search_web_for, engine.name, query.trim())
            binding.resultLabel.setTextColor(color)
            binding.root.setOnClickListener { onWebSearch() }
        }
    }

    private inner class MarksHolder(
        private val view: SearchMarksView
    ) : RecyclerView.ViewHolder(view) {
        fun bind() {
            view.bindProviders(
                SearchMarks.entries(view.context, labelPrefs, renderer(view.context), accent(view.context)) { chip ->
                    onChip(chip, query)
                }
            )
        }
    }

    private var iconRenderer: com.jwlei.nebula.data.IconRenderer? = null

    private fun renderer(context: android.content.Context): com.jwlei.nebula.data.IconRenderer =
        iconRenderer ?: com.jwlei.nebula.data.IconRenderer(context).also { iconRenderer = it }

    private fun accent(context: android.content.Context): Int = labelPrefs?.let { prefs ->
        com.jwlei.nebula.ui.theme.Styles.resolve(context, prefs)
            .of(surface).accent
    } ?: 0

    companion object {
        // item_drawer_app's paddingVertical and paddingHorizontal.
        const val TILE_PADDING_V_DP = 12
        const val TILE_PADDING_H_DP = 4
        // item_drawer_app's icon box.
        const val TILE_ICON_DP = 48
        private const val TYPE_TILE = 0
        private const val TYPE_ROW = 1
        private const val TYPE_WEB = 2
        private const val TYPE_FOLDER_TILE = 3
        private const val TYPE_FOLDER_ROW = 4
        private const val TYPE_MARKS_HEADER = 5
        private const val TYPE_LIST_HEADER = 6
        private const val TYPE_EMPTY = 7
        private const val TYPE_WEB_ROW = 8
        private const val TYPE_PRIVATE_HEADER = 9
        private const val TYPE_NO_MATCHES = 10
        private const val TYPE_LETTER = 11
        private const val EMPTY_PAD_DP = 32
        private const val EMPTY_BUTTON_SP = 16f
        private const val EMPTY_BUTTON_MIN_DP = 48
        private const val EMPTY_BUTTON_PAD_DP = 16
        private const val HEADER_KEY = "list-header"
        private const val PRIVATE_HEADER_KEY = "private-header"
        // Rows of spare tiles a grid keeps, and RecyclerView's own count.
        private const val POOL_ROWS = 8
        private const val DEFAULT_POOL = 5
        private const val WEB_ROW_ID = -2L
        private const val EMPTY_ROW_ID = -1L

        // Folders merged in among the apps by name, in the list's direction
        // and the apps' own alphabet (LabelOrder). The folders come in the
        // groups' own order (the one Move up/down sets), so they are sorted
        // here; a single sweep then interleaves them.
        // Nebula: what a row redrawn in place is told with, which keeps its view.
        private val REDRAW = Any()

        // Nebula: whether a row of items() shows one of these. inFolder: the
        // apps a folder's icon and badge are drawn from.
        fun shows(item: Any, changed: ChangedApps, inFolder: (FolderEntry) -> List<LaunchableApp>): Boolean =
            when (item) {
                is Entry -> changed.has(item.app)
                is FolderEntry -> changed.onFolderOf(inFolder(item))
                else -> false
            }

        // Nebula: whether two slices of items() look the same, row for row, as
        // the list's own diff has it (applyFilter), but that a folder whose
        // icon is the one it had is the same.
        fun lookAlike(some: List<Any>, others: List<Any>): Boolean =
            some.size == others.size && some.indices.all { alike(some[it], others[it]) }

        private fun alike(one: Any, other: Any): Boolean = when {
            one is Entry && other is Entry -> one.app == other.app
            one is FolderEntry && other is FolderEntry ->
                one.group == other.group && one.icon === other.icon && one.members == other.members
            else -> one === other
        }

        fun <T> mergeByLabel(apps: List<T>, folders: List<T>, descending: Boolean, label: (T) -> String): List<T> {
            val byName = com.jwlei.nebula.data.LabelOrder.by(label = label)
            val order = if (descending) byName.reversed() else byName
            val sortedFolders = folders.sortedWith(order)
            val merged = ArrayList<T>(apps.size + folders.size)
            var folderIndex = 0
            apps.forEach { app ->
                while (folderIndex < sortedFolders.size && order.compare(sortedFolders[folderIndex], app) <= 0) {
                    merged.add(sortedFolders[folderIndex++])
                }
                merged.add(app)
            }
            while (folderIndex < sortedFolders.size) merged.add(sortedFolders[folderIndex++])
            return merged
        }
    }
}
