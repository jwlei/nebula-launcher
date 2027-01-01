package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import android.view.View
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.AppDrawerAdapter
import com.jwlei.nebula.ui.DrawerColumns
import com.jwlei.nebula.ui.DrawerGrow
import com.jwlei.nebula.ui.DrawerLayoutManager
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerTabList
import com.jwlei.nebula.ui.FastScrollMath
import com.jwlei.nebula.ui.ItemIcons
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PageRows
import com.jwlei.nebula.ui.RestLine
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.theme.ResolvedSurface

// Nebula: a tab's list in the whole app drawer in small (ScreenSample): the
// drawer's own list (AppDrawerAdapter, DrawerTabList) at the screen's size, so
// its folders, letters, order and rows are the ones the drawer has. It isn't
// scrolled, and nothing in it is opened.
internal class DrawerListSample(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val screen: ScreenSample.Window
) {
    // key: the tab's, null for All. prefs: as that tab's list goes by them
    // (DrawerTabOrder.shown). rowPlaces: how many apps the favorites row shows.
    // header: that row, where it scrolls with the list; null where it stands
    // still over or under it.
    class Tab(val key: String?, val prefs: LauncherPrefs, val rowPlaces: Int, val header: View? = null)

    private val lists = DrawerTabList(viewModel)
    private val icons = ItemIcons(context, viewModel)
    private val adapter = AppDrawerAdapter(
        viewModel.appCatalog(), decorateIcon = { icon, _ -> icon }, onClick = { _, _ -> },
        onLongPress = { _, _ -> }, onWebSearch = {}
    )
    private val line = RestLine(context, adapter::isRestAt)
    private val share = Runnable { shareHeight() }

    val view = RecyclerView(context).apply {
        adapter = this@DrawerListSample.adapter
        itemAnimator = null
        addItemDecoration(line)
        // Posted: a list drops a layout asked for in one (DrawerController.watchGridHeight).
        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> if (inner + row() != sharedFrom) post(share) }
    }

    // The height its rows had when they were last shared out, with that of a
    // favorites row which stands still over or under it, in their way.
    private var sharedFrom = 0
    var row: () -> Int = { 0 }

    private var tab = Tab(null, LauncherPrefs(), 0)
    private val inner: Int get() = view.height - view.paddingTop - view.paddingBottom

    fun sections(): List<FastScrollMath.Section> = adapter.fastScrollSections()

    fun show(tab: Tab, look: ResolvedSurface) {
        this.tab = tab
        val prefs = tab.prefs
        line.color = look.text
        adapter.displayMode =
            if (prefs.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST) AppDrawerAdapter.DisplayMode.ROW
            else AppDrawerAdapter.DisplayMode.TILE
        adapter.columns = columns(prefs)
        adapter.emptyState = AppDrawerAdapter.EmptyState(
            context.getString(R.string.drawer_tab_empty), context.getString(R.string.select_apps),
            ColorUtils.setAlphaComponent(look.text, EMPTY_ALPHA), look.accent
        ) {}.takeIf { viewModel.drawerTabGroups().any { it.id == tab.key } }
        layOut(prefs)
        adapter.setHeader(tab.header)
        fill()
    }

    // The settings a bar moves, as it moves: the icons, the room at the sides.
    fun tick(iconScale: Float, prefs: LauncherPrefs) {
        val width = (screen.width - view.paddingLeft - view.paddingRight) / columns(prefs)
        val wider = adapter.tileWidthPx != width
        adapter.tileWidthPx = width
        val redrawn = adapter.setDisplay(iconScale, prefs.drawer.drawerLabels, prefs)
        if (wider && !redrawn) adapter.notifyItemRangeChanged(0, adapter.itemCount)
        if (wider || redrawn) shareHeight()
    }

    private fun columns(prefs: LauncherPrefs): Int = when (prefs.drawer.drawerStyle) {
        DrawerStyle.VERTICAL_LIST -> 1
        else -> DrawerColumns.count(prefs, columnsWindow(context, screen))
    }

    private fun layOut(prefs: LauncherPrefs) {
        val columns = columns(prefs)
        val kept = (view.layoutManager as? DrawerLayoutManager)?.takeIf { it.spanCount == columns }
        val manager = kept ?: DrawerLayoutManager(context, columns, adapter::isLetterAt).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int = adapter.spanSizeAt(position, columns)
            }
        }
        manager.grow = DrawerGrow.shown(prefs)
        if (kept == null) view.layoutManager = manager
    }

    private fun fill() {
        val prefs = tab.prefs
        val columns = columns(prefs)
        val folders = lists.folders(tab.key).map { group ->
            val members = viewModel.drawerFolderApps(group)
            AppDrawerAdapter.FolderEntry(group, icons.drawerFolderIcon(group, members), members)
        }
        adapter.customOrder =
            DrawerExtras.of(prefs).orderOf(tab.key).takeIf { prefs.drawer.drawerSort == DrawerSort.CUSTOM }
        adapter.leftOut = lists.leftToRow(tab.key, prefs, columns, tab.rowPlaces)
        adapter.letterList = lists.letters(prefs)
        adapter.submit(
            lists.beside(tab.key, folders.flatMap { it.members }, prefs), folders, prefs.drawer.drawerFoldersFirst,
            AppDrawerAdapter.Order.of(prefs.drawer.drawerSort), replace = true
        )
        view.scrollToPosition(0)
        shareHeight()
    }

    // Rows set: the list's height shared out between them, as the drawer does
    // (DrawerController.refreshGridRows). The paged style's first page is the
    // same: with no rows set it has as many as fit, never a cut one, and the
    // favorites row takes some of them (PageRows).
    private fun shareHeight() {
        val whole = inner + row()
        sharedFrom = whole
        val prefs = tab.prefs
        if (inner <= 0 || prefs.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST) return
        val paged = prefs.drawer.drawerStyle == DrawerStyle.PAGED_GRID
        val onSide = screen.width > screen.height
        val land = prefs.drawer.drawerRowsLand.takeIf { onSide && it > 0 }
        val rows = land ?: prefs.drawer.drawerRows.takeIf { it > 0 || !paged } ?: pageRows(whole)
        val (shown, height) = if (paged) PageRows.of(rows, whole, row()).first to inner else rows to whole
        adapter.shareRows(view, shown, height, floored = onSide && land == null)
    }

    // As DrawerController.pageRows: a tile's least height, and what its icon grew.
    private fun pageRows(height: Int): Int {
        val grown = context.dp(TILE_ICON_DP) * (DrawerColumns.iconScale(tab.prefs) - 1f).coerceAtLeast(0f)
        return (height / (context.dp(TILE_MIN_DP) + grown)).toInt().coerceAtLeast(LEAST_PAGE_ROWS)
    }

    companion object {
        private const val EMPTY_ALPHA = 0xB3
        private const val TILE_ICON_DP = 48
        private const val TILE_MIN_DP = 98
        private const val LEAST_PAGE_ROWS = 3

        // The columns' window for the screen it stands for, upright on a turned phone.
        fun columnsWindow(context: Context, screen: ScreenSample.Window?): DrawerColumns.Window {
            val window = DrawerColumns.Window.screen(context)
            return screen?.let { window.copy(widthPx = it.width, landscape = it.width > it.height) } ?: window
        }
    }
}
