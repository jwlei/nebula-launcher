package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.lifecycle.viewModelScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ViewSearchOverlayBinding
import com.supernova.launcher.ui.BoundedRecyclerView
import com.supernova.launcher.ui.DrawerColumns
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SearchAppTab
import com.supernova.launcher.ui.SearchResultsAdapter
import com.supernova.launcher.ui.SearchWindowLook
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.Styles
import kotlinx.coroutines.launch

// Nebula: the Search page's preview: the search window itself
// (view_search_overlay), painted as the window paints it (SearchWindowLook)
// and filled by its own results list (SearchResultsAdapter) with samples
// (SearchPreviewSamples), at the screen's width for SettingsPreviewView to
// shrink into the card. It shows a query typed, or the window as it opens.
internal class SearchPreview(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val prefs: LauncherPrefs,
    private val page: SearchPreviewPage,
    // Its first results and the ones the page's last change is about, no more
    // (SearchPreviewFew).
    private val few: Boolean = false
) {
    // How many results that leaves out, about.
    var leftOut = 0
        private set

    private val ui = ViewSearchOverlayBinding.inflate(LayoutInflater.from(context))
    private val windowMode = prefs.searchWindowMode.floats
    private var shownTab: SearchAppTab? = null

    // The window on the keyboard, its field under its list.
    private val up = SearchWindowLook.growsUp(prefs)
    private val columns = DrawerColumns.count(prefs, DrawerColumns.Window.screen(context))
    private val adapter = SearchResultsAdapter(viewModel.appCatalog(), SearchPreviewSamples.callbacks()) {
        viewModel.state.value.pausedApps
    }

    // The full-screen window's plate, which the preview wears edge to edge
    // so it fills the card; null for the floating window, which shows its
    // own card on the wallpaper.
    val plate: Drawable?

    // A picture of the window: it takes no tap, focus or screen reader.
    val view: View = Stage(context).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }

    init {
        val styles = Styles.resolve(context, prefs)
        SearchWindowLook.arrange(ui, up)
        SearchWindowLook.paint(ui, prefs, styles, windowMode)
        plate = if (windowMode) null else ui.root.background.also { ui.root.background = null }
        val cards = SearchPreviewSamples.cardBinder(viewModel)
        SearchWindowLook.paintResults(adapter, cards, styles)
        adapter.setCardBinder(cards)
        adapter.columns = columns
        adapter.growsUp = up
        ui.searchInput.isFocusable = false
        ui.searchResults.apply {
            maxHeight = BoundedRecyclerView.NO_CAP
            // Its foot is its far end: the top, under the field.
            if (up) setPadding(0, paddingBottom, 0, 0)
            isNestedScrollingEnabled = false
            itemAnimator = null
            layoutManager = LinearLayoutManager(context).apply { reverseLayout = up }
            adapter = this@SearchPreview.adapter
            layoutParams = (layoutParams as LinearLayout.LayoutParams).apply {
                height = ViewGroup.LayoutParams.WRAP_CONTENT
                weight = 0f
            }
        }
        // The floating card inset on the wallpaper, as the window sits.
        val side = if (windowMode) context.dp(SearchWindowLook.SIDE_DP).toInt() else 0
        val gap = if (windowMode) context.dp(WINDOW_GAP_DP) else 0
        (view as ViewGroup).addView(
            ui.root,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(side, gap, side, gap)
                if (up) gravity = android.view.Gravity.BOTTOM
            }
        )
    }

    fun show(typing: Boolean) {
        val typed = if (typing) SearchPreviewSamples.typed(context, viewModel, prefs, columns) else null
        if (typed != null) {
            ui.searchInput.setText(typed.query)
            val topHit = typed.topHit.takeIf { !few || SearchPreviewFew.topHit(typed.results, page.about) }
            val results = if (few) {
                SearchPreviewFew.results(typed.results, page.about, topHit != null, columns)
            } else {
                typed.results
            }
            leftOut = typed.results.size - results.size
            // The web's row of marks is the adapter's own, by the settings.
            val shown = if (few) SearchPreviewFew.prefs(prefs, page.about) else prefs
            adapter.submitResults(results, typed.query, topHit, shown, prefs.searchAppsOneRow)
            SearchWindowLook.complete(ui.searchGhost, typed.query, typed.results)
            return
        }
        ui.searchInput.text = null
        ui.searchGhost.text = null
        // As SearchController has it: the floating window's apps are in tabs.
        shownTab = page.tab
        val tab = page.tab.takeIf { windowMode && prefs.searchRecentApps }
        val empty = SearchPreviewSamples.empty(viewModel, prefs, columns, immersive = !windowMode, tab = tab)
        val recents = page.about == SearchPart.RECENT || empty.frequent.isEmpty()
        val shortcuts = page.about == SearchPart.SHORTCUT
        leftOut = if (few) empty.allApps.size / columns + empty.recents.size else 0
        adapter.submitZeroState(
            prefs,
            empty.shortcuts.takeIf { !few || shortcuts }.orEmpty(),
            empty.frequent,
            empty.allApps.takeIf { !few }.orEmpty(),
            recents = empty.recents.takeIf { !few || recents }.orEmpty(),
            appTab = tab
        )
    }

    // The tab last picked in the window, which is read from disk.
    fun readTab() {
        viewModel.viewModelScope.launch {
            page.tab = viewModel.searchAppTab()
            if (!page.typing && shownTab != page.tab) show(typing = false)
        }
    }

    // Takes every touch before the window's views do, and leaves it to the
    // settings page under it (its scroll).
    private class Stage(context: Context) : FrameLayout(context) {
        override fun dispatchTouchEvent(ev: MotionEvent): Boolean = false
    }

    private companion object {
        // Above and below the floating card, inside the preview.
        const val WINDOW_GAP_DP = 8
    }
}
