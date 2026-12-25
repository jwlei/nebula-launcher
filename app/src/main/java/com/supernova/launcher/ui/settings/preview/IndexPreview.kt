package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.IndexGrid
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.AppDrawerAdapter
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.IndexAppsLayout
import com.supernova.launcher.ui.IndexFill
import com.supernova.launcher.ui.IndexLetters
import com.supernova.launcher.ui.IndexReveal
import com.supernova.launcher.ui.IndexSearchPanel
import com.supernova.launcher.ui.IndexSearchViews
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.RestLine
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the head of Search by index (IndexSearchPanel) for its settings
// page, in the panel's own pieces: the title, and as many rows of the phone's
// own letters as fit, cut off at the foot of a page's room for it. One height
// at every size and column count, so dragging a bar never moves the list
// under the finger.
// Or a letter's apps, as page says (IndexPreviewPage).
// blurs: puts a tile's blur on it, as the preview draws one.
class IndexPreview(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val textColor: Int,
    private val page: IndexPreviewPage,
    private val blurs: (View) -> Unit
) {

    private val apps by lazy { IndexReveal().apps(viewModel) }

    private val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
    private val tiles = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = false
    }

    // The panel's own cells, which take no touch here.
    private val adapter = AppDrawerAdapter(
        viewModel.appCatalog(), decorateIcon = { icon, _ -> icon },
        onClick = { _, _ -> }, onLongPress = { _, _ -> }, onWebSearch = {}
    ).apply { surface = SurfaceId.INDEX }
    private val list = object : RecyclerView(context) {
        override fun dispatchTouchEvent(ev: MotionEvent): Boolean = false
    }.also {
        it.itemAnimator = null
        it.adapter = adapter
    }
    private var restAt: Int? = null

    init {
        list.addItemDecoration(RestLine(context) { it == restAt }.also { it.color = textColor })
    }

    // What the tiles have where nothing cuts them off.
    private var tilesHeight = context.dp(TILES_DP)

    // The Bottom margin as it comes. Cut off, the tiles run on to the foot
    // of the preview over this much of it; a larger one shows under them.
    private val defaultFoot = context.dp(SurfaceSpacing.index(LauncherPrefs()).foot)

    private val tilesRoom = FrameLayout(context).apply {
        addView(tiles, FrameLayout.LayoutParams(MATCH, WRAP))
        addView(list, FrameLayout.LayoutParams(MATCH, WRAP))
    }

    // How much taller it is with nothing cut off, at the panel's own size.
    var cutOff = 0
        private set

    val view: View = object : LinearLayout(context) {
        // Its tiles and buttons are the panel's, which take taps.
        override fun dispatchTouchEvent(ev: MotionEvent): Boolean = false

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val most = PreviewRoom.inSpec(heightMeasureSpec) ?: Int.MAX_VALUE
            val margin = (paddingBottom - defaultFoot).coerceAtLeast(0)
            tilesRoom.layoutParams.height =
                minOf(tilesHeight, most - context.dp(HEADER_DP) - margin).coerceAtLeast(context.dp(TILES_MIN_DP))
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            val whole = context.dp(HEADER_DP) + tilesHeight + paddingBottom
            val least = context.dp(HEADER_DP) + tilesRoom.measuredHeight + margin
            setMeasuredDimension(measuredWidth, measuredHeight.coerceIn(least, maxOf(least, most)))
            cutOff = whole - measuredHeight
        }
    }.apply {
        orientation = LinearLayout.VERTICAL
        clipToPadding = false
        // A picture of the panel: nothing on it takes a tap or is read out.
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(header, LinearLayout.LayoutParams(MATCH, context.dp(HEADER_DP)))
        addView(tilesRoom, LinearLayout.LayoutParams(MATCH, context.dp(TILES_DP)))
    }

    fun show(prefs: LauncherPrefs) {
        val room = SurfaceSpacing.index(prefs)
        val edge = context.dp(room.side)
        header.setPadding(edge, 0, edge, 0)
        tiles.setPadding(edge, 0, edge, 0)
        placeFoot(context.dp(room.foot))
        val views = IndexSearchViews(
            context, textColor, LabelStyler.typeface(prefs, LabelContext.DRAWER), context.dp(room.gap)
        )
        val width = context.resources.displayMetrics.widthPixels
        val look = if (page.showsApps) IndexApps.look(prefs) else null
        val columns = look?.let { IndexAppsLayout.columns(context, it, width) } ?: 1
        val groups = IndexLetters.of(apps, prefs, columns, viewModel::sortedApps)
        val letters = groups.map { it.first }
        val (grid, tile) = views.tileGrid(letters.size, width - edge * 2, prefs)
        val (letter, its) = groups.takeIf { look != null }
            ?.let { IndexPreviewPage.letterAt(it.map { g -> g.second.items.size }, columns, page.aboutPosition) }
            ?.let(groups::get) ?: (null to null)
        tiles.visibility = if (letter == null) View.VISIBLE else View.GONE
        list.visibility = if (letter == null) View.GONE else View.VISIBLE
        showHeader(prefs, views, letter)
        if (look != null && its != null) {
            restAt = its.restAt
            placeApps(IndexPreviewPage.position(prefs))
            // Rows share the panel's own height, more of it than shows here.
            val height = if (room.fixedSize) IndexGrid.height(grid.rows, tile, context.dp(room.rowGap)) else 0
            IndexAppsLayout(list, adapter).show(its.items, look, width, height)
        } else {
            showTiles(prefs, views, letters, grid.columns, tile)
        }
    }

    private fun showTiles(
        prefs: LauncherPrefs,
        views: IndexSearchViews,
        letters: List<String>,
        columns: Int,
        side: Int
    ) {
        val gap = context.dp(SurfaceSpacing.index(prefs).rowGap)
        val rows = ((tilesHeight + gap) / (side + gap)).coerceAtLeast(1)
        val look = IndexSearchViews.TileLook.of(context, prefs).also { it.blurs = blurs }
        val shown = letters.take(columns * rows).map { letter ->
            views.letterTile(letter, side, look) {}
        }
        tiles.removeAllViews()
        views.rows(shown, columns, side).forEachIndexed { i, row ->
            tiles.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply { if (i > 0) topMargin = gap })
        }
    }

    // Where the apps lie in the room, as the panel's own scroll has them
    // (IndexSearchViews.CappedScroll).
    private fun placeApps(fill: IndexFill) {
        val params = list.layoutParams as FrameLayout.LayoutParams
        val gravity = when (fill) {
            IndexFill.TOP -> Gravity.TOP
            IndexFill.CENTER -> Gravity.CENTER_VERTICAL
            IndexFill.BOTTOM -> Gravity.BOTTOM
        }
        if (params.gravity != gravity) list.layoutParams = params.apply { this.gravity = gravity }
    }

    // The panel's Bottom margin under the tiles, taken from their room so
    // the preview keeps one height while its bar is dragged.
    private fun placeFoot(foot: Int) {
        view.setPadding(0, 0, 0, foot)
        val height = (context.dp(TILES_DP) - foot).coerceAtLeast(context.dp(TILES_MIN_DP))
        if (tilesHeight == height) return
        tilesHeight = height
        view.requestLayout()
    }

    // letter: the one open, null on the letters.
    private fun showHeader(prefs: LauncherPrefs, views: IndexSearchViews, letter: String?) {
        val title = views.title(if (letter == null) IndexSearchViews.TITLE_SP else IndexSearchPanel.LETTER_SP)
        when {
            letter != null -> title.text = letter
            prefs.indexTitle -> title.setText(R.string.action_index_search)
        }
        val back = views.button(R.drawable.ic_index, context.getString(R.string.index_search_back)) {}
        val drawer = views.button(R.drawable.ic_settings_drawer, context.getString(R.string.action_open_drawer)) {}
        val size = context.dp(HEADER_DP)
        header.removeAllViews()
        header.addView(title, LinearLayout.LayoutParams(0, WRAP, 1f))
        listOfNotNull(back.takeIf { letter != null }, drawer)
            .forEach { header.addView(it, LinearLayout.LayoutParams(size, size)) }
    }

    private companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT

        // As the panel's own.
        const val HEADER_DP = 64

        // Two rows of the default tiles, and the room under them, the
        // Bottom margin's included; at least a row of them.
        const val TILES_DP = 160
        const val TILES_MIN_DP = 64
    }
}
