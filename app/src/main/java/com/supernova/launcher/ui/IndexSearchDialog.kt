package com.supernova.launcher.ui

import android.app.Activity
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.ComponentDialog
import androidx.activity.addCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.AppIndex
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Search by index (Nebula, the INDEX_SEARCH action): a panel at the foot of
// the home screen with a tile for each first letter the drawer's apps start
// with; a tile shows that letter's apps, to open with a tap. Back goes from
// a letter to the tiles, then closes; a tap beside the panel closes it, and
// a Home press too (OpenDialogs). Over the dock where there is one, which
// stays in sight below it.
class IndexSearchDialog(private val activity: Activity, private val host: Host) {

    interface Host {
        fun prefs(): LauncherPrefs
        // The drawer's apps, in its order.
        fun apps(): List<LaunchableApp>
        fun icon(app: LaunchableApp): Drawable?
        fun launch(view: View, app: LaunchableApp)
        fun openSearch()
        // The dock's top edge on the screen while it shows, else null.
        fun dockTop(): Int?
    }

    private var dialog: ComponentDialog? = null
    private var groups: List<Pair<String, List<LaunchableApp>>> = emptyList()
    private var shownKey: String? = null
    private lateinit var views: IndexSearchViews
    private lateinit var header: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var scroll: IndexSearchViews.CappedScroll

    fun show() {
        if (dialog?.isShowing == true) return
        groups = AppIndex.group(host.apps()) { it.label }
        val surface = Styles.resolve(activity, host.prefs()).of(SurfaceId.DRAWER)
        val tile = (TILE_ALPHA shl IndexSearchViews.ALPHA_SHIFT) or (surface.surface and IndexSearchViews.RGB)
        views = IndexSearchViews(activity, surface.text, tile)
        val root = FrameLayout(activity).apply {
            background = views.fade(surface.surface)
            setOnClickListener { dialog?.dismiss() }
        }
        val panel = buildPanel()
        root.addView(panel, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            fit(view, panel, insets)
            insets
        }
        val created = ComponentDialog(activity, android.R.style.Theme_Translucent_NoTitleBar).apply {
            setContentView(root)
            onBackPressedDispatcher.addCallback(this) { if (shownKey != null) showTiles() else dismiss() }
        }
        created.window?.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, false)
            // The home screen's own choice: a hidden status bar stays hidden.
            val home = ViewCompat.getRootWindowInsets(activity.window.decorView)
            if (home != null && !home.isVisible(WindowInsetsCompat.Type.statusBars())) {
                WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.statusBars())
            }
        }
        dialog = created
        showTiles()
        created.show()
        OpenDialogs.track(created)
        enter(panel)
    }

    private fun buildPanel(): LinearLayout {
        val side = activity.dp(SIDE_DP)
        header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        body = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        scroll = IndexSearchViews.CappedScroll(activity).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(body)
        }
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            // Taps between the tiles stay on the panel.
            isClickable = true
            setPadding(side, 0, side, 0)
            addView(header, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, activity.dp(HEADER_DP)))
            addView(scroll, LinearLayout.LayoutParams(MATCH, WRAP))
        }
    }

    // Above the dock, or the navigation bar where there is no dock, and no
    // taller than the screen leaves below the status bar.
    private fun fit(root: View, panel: View, insets: WindowInsetsCompat) {
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val height = root.height.takeIf { it > 0 } ?: activity.resources.displayMetrics.heightPixels
        val bottom = host.dockTop()?.let { height - it } ?: bars.bottom
        (panel.layoutParams as FrameLayout.LayoutParams).bottomMargin = bottom + activity.dp(FOOT_DP)
        panel.setPadding(bars.left + activity.dp(SIDE_DP), 0, bars.right + activity.dp(SIDE_DP), 0)
        scroll.maxHeight = (height - bars.top - bottom - activity.dp(HEADER_DP + FOOT_DP * 2)).coerceAtLeast(0)
        panel.requestLayout()
    }

    private fun showTiles() {
        shownKey = null
        header.removeAllViews()
        header.addView(
            views.title(TITLE_SP).apply { text = activity.getString(R.string.index_search_title) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        val tiles = groups.map { (key, _) -> views.letterTile(key) { showLetter(key) } }
        fill(views.rows(tiles, TILE_COLUMNS, cellSize(TILE_COLUMNS)))
    }

    private fun showLetter(key: String) {
        val apps = groups.firstOrNull { it.first == key }?.second ?: return
        shownKey = key
        header.removeAllViews()
        header.addView(
            views.title(LETTER_SP).apply {
                text = key
                // The letter goes back to the tiles, as Back does.
                setOnClickListener { showTiles() }
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        header.addView(
            views.button(R.drawable.ic_search, activity.getString(R.string.action_open_search)) {
                dialog?.dismiss()
                host.openSearch()
            },
            LinearLayout.LayoutParams(activity.dp(HEADER_DP), activity.dp(HEADER_DP))
        )
        val iconPx = activity.dp(ICON_DP)
        val cells = apps.map { app ->
            views.appCell(app.label, host.icon(app), iconPx) { cell ->
                host.launch(cell, app)
                dialog?.dismiss()
            }
        }
        fill(views.rows(cells, APP_COLUMNS, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun fill(rows: List<LinearLayout>) {
        body.removeAllViews()
        rows.forEachIndexed { i, row ->
            body.addView(row, LinearLayout.LayoutParams(MATCH, WRAP).apply {
                if (i > 0) topMargin = activity.dp(ROW_GAP_DP)
            })
        }
        scroll.scrollTo(0, 0)
        if (Animations.enabled(host.prefs())) {
            body.alpha = 0f
            body.animate().alpha(1f).setDuration(Animations.duration(host.prefs(), SWAP_MS))
                .setInterpolator(Motion.OUT).start()
        }
    }

    // Square tiles: the panel's width, less its sides and the gaps, shared.
    private fun cellSize(columns: Int): Int {
        val width = activity.resources.displayMetrics.widthPixels - activity.dp(SIDE_DP) * 2
        return (width - activity.dp(IndexSearchViews.GAP_DP) * (columns - 1)) / columns
    }

    private fun enter(panel: View) {
        val prefs = host.prefs()
        if (!Animations.enabled(prefs)) return
        panel.alpha = 0f
        panel.translationY = activity.dp(ENTER_RISE_DP.toFloat())
        panel.animate().alpha(1f).translationY(0f)
            .setDuration(Animations.duration(prefs, ENTER_MS)).setInterpolator(Motion.OUT).start()
    }

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        const val TILE_COLUMNS = 5
        const val APP_COLUMNS = 4
        const val SIDE_DP = 24
        const val HEADER_DP = 64
        const val FOOT_DP = 16
        const val ROW_GAP_DP = 16
        const val ICON_DP = 56
        const val TITLE_SP = 28f
        const val LETTER_SP = 34f
        const val TILE_ALPHA = 0xB3
        const val ENTER_RISE_DP = 24
        const val ENTER_MS = 180L
        const val SWAP_MS = 120L
    }
}
