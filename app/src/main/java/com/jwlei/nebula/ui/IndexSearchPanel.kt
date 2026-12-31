package com.jwlei.nebula.ui

import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.jwlei.nebula.R
import com.jwlei.nebula.data.IndexGrid
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Search by index (Nebula, the INDEX_SEARCH action), in the app drawer in place
// of its list (DrawerController.showIndexSearch): a tile for each first letter
// the drawer's apps start with, at the foot where a thumb reaches. A tile shows
// that letter's apps as the drawer shows its own (tiles or rows, icons, labels,
// font, tap and long press). The header has the way back to the letters and, on
// the tiles too, the drawer's full list; that button held has a menu for the
// hidden and private apps (IndexMenu). Back goes from a letter to the tiles
// (back()), and from the tiles closes the drawer, as a tap off the panel does
// from either.
class IndexSearchPanel(private val container: ViewGroup, private val host: Host) {

    interface Host {
        fun prefs(): LauncherPrefs
        // The letters with the drawer's apps, and those revealed, under each
        // (IndexReveal.letters).
        fun letters(reveal: IndexReveal): List<Pair<String, LetterApps>>
        val hiddenShown: Boolean
        fun toggleHidden()
        // A menu of these rows, and the page's settings, at the anchor.
        fun showMenu(anchor: View, rows: (NebulaPopupMenu) -> Unit)
        // A list of the drawer's own showing apps, set out as the drawer is;
        // update: the letter it shows again, whose rows that stay keep still.
        // room: the height the panel holds for them, 0 for as much as they take.
        fun appList(apps: LetterApps, update: Boolean, room: Int): View
        // The drawer's full list, leaving the index.
        fun allApps()
        // Closes the drawer, index and all: a tap off the panel.
        fun close()
        fun textColor(): Int
        fun bottomInset(): Int
    }

    private val context = container.context
    private var root: FrameLayout? = null
    private var groups: List<Pair<String, LetterApps>> = emptyList()
    private var shownKey: String? = null
    private val lettersHeight: Int
        get() = views.tileGrid(groups.size, look.width, host.prefs())
            .let { (grid, side) -> IndexGrid.height(grid.rows, side, look.room.rowGap) }
    // The height a letter's apps have while the panel keeps one size.
    private val appsRoom: Int
        get() = if (look.room.fill == null) 0 else minOf(lettersHeight, scroll.maxHeight)
    private lateinit var views: IndexSearchViews
    private lateinit var panel: LinearLayout
    private lateinit var header: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var scroll: IndexSearchViews.CappedScroll
    // The drawer's full list, at the header's end: one view, moved over as the
    // header is rebuilt, and made anew with the colours on each show.
    private lateinit var drawerButton: View
    // The drawer's button held: the hidden and private apps.
    val menu = IndexMenu(context, host, { isShowing }, ::refresh)

    // A letter's apps and the tiles, said as either takes the other's place.
    private val speech by lazy { PlaceSpeech(scroll, R.string.action_index_search) }

    val isShowing: Boolean get() = root?.visibility == View.VISIBLE
    val isOnTiles: Boolean get() = shownKey == null

    // What scrolls in it, once it has been built.
    val scroller: View? get() = if (isShowing) scroll else null

    fun show() {
        groups = host.letters(menu.reveal)
        val shown = root ?: build().also { root = it }
        wear(Look.of(host, container))
        shown.visibility = View.VISIBLE
        shown.bringToFront()
        showTiles()
    }

    // Its spacing as set (SurfaceSpacing), in px, and where a letter's apps
    // start in a panel that keeps its size; null for one that fits them.
    private data class Room(val side: Int, val foot: Int, val gap: Int, val rowGap: Int, val fill: IndexFill?)

    // Everything the panel draws itself with, apart from the apps.
    private data class Look(
        val text: Int,
        val font: Typeface,
        val tiles: IndexSearchViews.TileLook,
        // The tiles' size, columns and rows, and whether the title shows.
        val grid: List<Any>,
        // A letter's apps set out on their own, and their labels.
        val apps: Pair<IndexApps, String>?,
        val room: Room,
        val bottomInset: Int,
        // The room for the tiles: the panel's, less its sides.
        val width: Int
    ) {
        companion object {
            fun of(host: Host, container: View): Look = host.prefs().let { prefs ->
                val context = container.context
                val width = container.width.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels
                val set = SurfaceSpacing.index(prefs)
                val room = Room(
                    context.dp(set.side), context.dp(set.foot), context.dp(set.gap), context.dp(set.rowGap),
                    set.fill.takeIf { set.fixedSize }
                )
                Look(
                    host.textColor(), LabelStyler.typeface(prefs, LabelContext.DRAWER),
                    IndexSearchViews.TileLook.of(context, prefs),
                    listOf(
                        prefs.index.indexTileSize, prefs.index.indexColumns, prefs.index.indexRows,
                        prefs.index.indexTitle
                    ),
                    IndexApps.of(prefs)?.to(prefs.labels.labelConfig),
                    room, host.bottomInset(), width - room.side * 2
                )
            }
        }
    }

    private lateinit var look: Look

    private fun wear(look: Look) {
        this.look = look
        views = IndexSearchViews(context, look.text, look.font, look.room.gap)
        drawerButton = views.button(R.drawable.ic_settings_drawer, context.getString(R.string.action_open_drawer)) {
            host.allApps()
        }
        menu.attach(drawerButton)
        // The sides pad the header and the tiles; a letter's list pads
        // itself as the drawer's does.
        val side = look.room.side
        header.setPadding(side, 0, side, 0)
        panel.setPadding(0, 0, 0, look.bottomInset + look.room.foot)
    }

    fun hide() {
        root?.visibility = View.GONE
        if (root != null) speech.at(PlaceSpeech.Place(), aloud = false)
        shownKey = null
        menu.reset()
    }

    // The drawer redrew its own list or look while this shows: an app
    // installed, uninstalled, renamed, hidden or sorted elsewhere, or other
    // colours, labels or tile settings. Only what changed is drawn again.
    fun refresh() {
        if (!isShowing) return
        val now = Look.of(host, container)
        val restyled = now != look
        if (restyled) wear(now)
        val before = groups.map { it.first }
        groups = host.letters(menu.reveal)
        val key = shownKey
        when (IndexRefresh.of(key, before, groups.map { it.first }, restyled)) {
            IndexRefresh.ROWS -> {
                host.appList(groups.first { it.first == key }.second, update = true, room = appsRoom)
                // Another letter may have come or gone.
                scroll.hold(look.room.fill, lettersHeight)
            }
            IndexRefresh.LETTER -> key?.let(::showLetter)
            IndexRefresh.TILES -> showTiles()
            IndexRefresh.NONE -> Unit
        }
    }

    // A letter's apps go back to the tiles; false when the tiles show.
    fun back(aloud: Boolean = true): Boolean {
        if (!isShowing || shownKey == null) return false
        showTiles(aloud)
        return true
    }

    private fun build(): FrameLayout {
        header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            // The tiles' shadows fall past their rows.
            clipChildren = false
        }
        scroll = IndexSearchViews.CappedScroll(context).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(body)
        }
        panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            // Taps between the tiles stay on the panel, not off it. Not a
            // stop for a screen reader, which would read it as a button
            // named after the title.
            isClickable = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(header, LinearLayout.LayoutParams(MATCH, context.dp(HEADER_DP)))
            addView(scroll, LinearLayout.LayoutParams(MATCH, WRAP))
        }
        return Root().apply {
            // A tap off the panel closes it, and keeps off the list's views.
            isClickable = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setOnClickListener { host.close() }
            addView(panel, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
            // No taller than the list's room, less the header.
            addOnLayoutChangeListener { view, _, top, _, bottom, _, oldTop, _, oldBottom ->
                if (bottom - top == oldBottom - oldTop) return@addOnLayoutChangeListener
                scroll.maxHeight = (view.height - context.dp(HEADER_DP) - panel.paddingBottom).coerceAtLeast(0)
                view.post { scroll.requestLayout() }
            }
            container.addView(this, FrameLayout.LayoutParams(MATCH, MATCH))
        }
    }

    private inner class Root : FrameLayout(context) {
        override fun onWindowVisibilityChanged(visibility: Int) {
            super.onWindowVisibilityChanged(visibility)
            if (visibility != VISIBLE) {
                menu.relock()
            } else if (IndexApps.letterOrder(host.prefs()).ranks) {
                // It stayed up while an app opened from it was in front, and
                // that launch moved an order by use.
                refresh()
            }
        }
    }

    private fun showTiles(aloud: Boolean = true) {
        val left = shownKey
        shownKey = null
        val prefs = host.prefs()
        val title = if (prefs.index.indexTitle) {
            views.title(IndexSearchViews.TITLE_SP).apply {
                text = context.getString(R.string.action_index_search)
                setAutoSizeTextTypeUniformWithConfiguration(
                    TITLE_LEAST_SP, IndexSearchViews.TITLE_SP.toInt(), 1, TypedValue.COMPLEX_UNIT_SP
                )
            }
        } else {
            View(context)
        }
        setHeader(title, drawerButton)
        val (grid, side) = views.tileGrid(groups.size, look.width, prefs)
        scroll.hold(null, 0)
        val tiles = groups.map { (key, _) ->
            views.letterTile(key, side, look.tiles) {
                // In the order of now, and with as many to a row as the list
                // is about to be laid out with.
                groups = host.letters(menu.reveal)
                showLetter(key)
            }
        }
        // Back from a letter: a screen reader goes on from that letter's
        // tile. The view it was on, in the letter's list, is gone.
        tiles.getOrNull(groups.indexOfFirst { it.first == left })?.let(SpokenRole::readFrom)
        body.setPadding(look.room.side, 0, look.room.side, 0)
        val rows = views.rows(tiles, grid.columns, side)
        // Rows the letters leave empty go above them, so the tiles stay at
        // the foot and the panel's top stays put.
        val spare = List(grid.rows - rows.size) { View(context).apply { minimumHeight = side } }
        fill(spare + rows)
        speech.at(PlaceSpeech.Place(), aloud)
    }

    private fun showLetter(key: String) {
        val apps = groups.firstOrNull { it.first == key }?.second ?: return
        shownKey = key
        // The way back to the letters comes in before the drawer's button,
        // which keeps its place at the end.
        val title = views.title(LETTER_SP).apply {
            text = key
            setOnClickListener { showTiles() }
        }
        setHeader(
            title,
            views.button(R.drawable.ic_index, context.getString(R.string.index_search_back)) { showTiles() },
            drawerButton
        )
        val list = host.appList(apps, update = false, room = appsRoom)
        (list.parent as? ViewGroup)?.removeView(list)
        body.setPadding(0, 0, 0, 0)
        // In the letters' own room, so the header stays where it was.
        scroll.hold(look.room.fill, lettersHeight)
        fill(listOf(list))
        speech.at(PlaceSpeech.Place(letter = key))
        // The tile that was tapped is gone: a screen reader goes on from
        // the letter, over its apps.
        SpokenRole.readFrom(title)
    }

    private fun setHeader(title: View, vararg buttons: View) {
        header.removeAllViews()
        header.addView(title, LinearLayout.LayoutParams(0, WRAP, 1f))
        val side = context.dp(HEADER_DP)
        buttons.forEach { header.addView(it, LinearLayout.LayoutParams(side, side)) }
    }

    private fun fill(rows: List<View>) {
        body.removeAllViews()
        rows.forEachIndexed { i, row ->
            body.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply {
                if (i > 0) topMargin = look.room.rowGap
            })
        }
        scroll.scrollTo(0, 0)
        val prefs = host.prefs()
        if (Animations.enabled(prefs)) {
            body.alpha = 0f
            body.animate().alpha(1f).setDuration(Animations.duration(prefs, SWAP_MS))
                .setInterpolator(Motion.OUT).start()
        }
    }

    companion object {
        // An open letter in the header.
        const val LETTER_SP = 34f
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        private const val HEADER_DP = 64
        private const val TITLE_LEAST_SP = 14
        private const val SWAP_MS = 120L
    }
}
