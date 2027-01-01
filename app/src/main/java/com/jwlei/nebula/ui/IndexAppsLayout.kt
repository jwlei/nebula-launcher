package com.jwlei.nebula.ui

import android.content.Context
import android.content.res.Configuration
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: sets a letter's apps out as the index has them set (IndexApps), in
// the drawer's own cells. For the panel and its settings page's preview.
internal class IndexAppsLayout(private val list: RecyclerView, private val adapter: AppDrawerAdapter) {

    private val context: Context = list.context

    // look: the prefs with IndexApps in the drawer's place. width: the list's,
    // its padding included. height: what the rows share out, 0 for none.
    fun show(apps: List<LaunchableApp>, look: LauncherPrefs, width: Int, height: Int, update: Boolean = false) {
        val side = context.dp(look.drawer.drawerPaddingH)
        val ends = context.dp(look.drawer.drawerPaddingV)
        list.setPadding(side, ends, side, ends)
        val rows = look.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST
        val columns = columns(context, look, width)
        adapter.displayMode = if (rows) AppDrawerAdapter.DisplayMode.ROW else AppDrawerAdapter.DisplayMode.TILE
        adapter.tileWidthPx = (width - side * 2).coerceAtLeast(1) / columns
        adapter.setDisplay(look.drawer.drawerIconScale, look.drawer.drawerLabels, look)
        setColumns(columns)
        adapter.submit(apps, replace = !update)
        shareRows(if (rows) 0 else look.drawer.drawerRows, height - ends * 2)
    }

    fun setColumns(columns: Int) {
        if ((list.layoutManager as? GridLayoutManager)?.spanCount == columns) return
        list.layoutManager = GridLayoutManager(context, columns).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int = adapter.spanSizeAt(position, spanCount)
            }
        }
    }

    // Rows set share the height, as the drawer's do (DrawerTileFit); more
    // apps than fill them scroll. Auto keeps the tiles at their own height.
    private fun shareRows(rows: Int, height: Int) {
        val measured = if (rows > 0 && height > 0) adapter.measureTile(list) else null
        val content = measured?.get(0) ?: 0
        val compact = measured?.get(1) ?: 0
        val row = if (measured == null) 0 else DrawerTileFit.rowHeight(height, rows, compact, isLandscape(context))
        if (row == adapter.tileHeightPx && content == adapter.tileContentPx && compact == adapter.tileCompactPx) return
        adapter.tileHeightPx = row
        adapter.tileContentPx = content
        adapter.tileCompactPx = compact
        adapter.notifyItemRangeChanged(0, adapter.itemCount)
    }

    companion object {
        // How many apps share a row, set or Auto, in a list that wide.
        fun columns(context: Context, look: LauncherPrefs, width: Int): Int {
            if (look.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST) return 1
            val metrics = context.resources.displayMetrics
            val wide = DeviceProfile.isWide(context)
            val cell = context.dp(if (wide) DrawerColumns.WIDE_CELL_DP else DrawerColumns.MIN_CELL_DP).toInt()
            val portrait = minOf(metrics.widthPixels, metrics.heightPixels).takeIf { isLandscape(context) }
            return IndexApps.columns(
                look.drawer.drawerColumns, width, (cell * look.drawer.drawerIconScale.coerceAtLeast(1f)).toInt(),
                portrait, DrawerColumns.most(wide)
            )
        }

        private fun isLandscape(context: Context): Boolean =
            context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }
}
