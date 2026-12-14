package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.supernova.launcher.R
import com.supernova.launcher.data.AppIndex
import com.supernova.launcher.data.IndexGrid
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.IndexSearchViews
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the head of Search by index (IndexSearchPanel) for its settings
// page, in the panel's own pieces: the title, and as many rows of the phone's
// own letters as fit. One height at every size and column count, so dragging
// a bar never moves the list under the finger.
// blurs: puts a tile's blur on it, as the preview draws one.
class IndexPreview(
    private val context: Context,
    viewModel: LauncherViewModel,
    private val textColor: Int,
    private val blurs: (View) -> Unit
) {

    private val apps = viewModel.visibleApps()

    private val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
    private val tiles = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = false
    }

    val view: View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        // A picture of the panel: nothing on it takes a tap or is read out.
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(header, LinearLayout.LayoutParams(MATCH, context.dp(HEADER_DP)))
        val room = FrameLayout(context).apply { addView(tiles, FrameLayout.LayoutParams(MATCH, WRAP)) }
        addView(room, LinearLayout.LayoutParams(MATCH, context.dp(TILES_DP)))
    }

    fun show(prefs: LauncherPrefs) {
        val room = SurfaceSpacing.index(prefs)
        val edge = context.dp(room.side)
        view.setPadding(edge, 0, edge, 0)
        val views = IndexSearchViews(
            context, textColor, LabelStyler.typeface(prefs, LabelContext.DRAWER), context.dp(room.gap)
        )
        showHeader(prefs, views)
        val together = SurfaceSpacing.numbersTogether(prefs)
        val letters = AppIndex.group(apps, numbersTogether = together) { it.label }.map { it.first }
        val columns = IndexGrid.shape(letters.size, prefs.indexColumns, prefs.indexRows).columns
        val cell = views.cellSize(context.resources.displayMetrics.widthPixels - edge * 2, columns)
        val side = cell * prefs.indexTileSize.coerceIn(IndexGrid.SIZE_MIN, IndexGrid.SIZE_MAX) / IndexGrid.SIZE_MAX
        val gap = context.dp(room.rowGap)
        val rows = ((context.dp(TILES_DP) + gap) / (side + gap)).coerceAtLeast(1)
        val look = IndexSearchViews.TileLook.of(context, prefs).also { it.blurs = blurs }
        val shown = letters.take(columns * rows).map { letter ->
            views.letterTile(letter, side, look) {}
        }
        tiles.removeAllViews()
        views.rows(shown, columns, side).forEachIndexed { i, row ->
            tiles.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { if (i > 0) topMargin = gap })
        }
    }

    private fun showHeader(prefs: LauncherPrefs, views: IndexSearchViews) {
        val title = views.title(IndexSearchViews.TITLE_SP)
        if (prefs.indexTitle) title.setText(R.string.action_index_search)
        val drawer = views.button(R.drawable.ic_settings_drawer, context.getString(R.string.action_open_drawer)) {}
        val size = context.dp(HEADER_DP)
        header.removeAllViews()
        header.addView(title, LinearLayout.LayoutParams(0, WRAP, 1f))
        header.addView(drawer, LinearLayout.LayoutParams(size, size))
    }

    private companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT

        // As the panel's own.
        const val HEADER_DP = 64

        // Two rows of the default tiles, and the room under them.
        const val TILES_DP = 160
    }
}
