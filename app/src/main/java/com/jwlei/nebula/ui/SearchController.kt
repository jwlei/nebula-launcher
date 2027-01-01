package com.jwlei.nebula.ui

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.databinding.ActivityLauncherBinding
import com.jwlei.nebula.databinding.ViewSearchOverlayBinding
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.search.AppSearchProvider
import com.jwlei.nebula.search.ContactAction
import com.jwlei.nebula.search.ContactSearchProvider
import com.jwlei.nebula.search.MathSearchProvider
import com.jwlei.nebula.search.PhoneSettingsProvider
import com.jwlei.nebula.search.PhoneIntents
import com.jwlei.nebula.search.QuickActionProvider
import com.jwlei.nebula.search.SearchOrchestrator
import com.jwlei.nebula.search.SearchResult
import com.jwlei.nebula.search.ShortcutSearchProvider
import com.jwlei.nebula.search.WebProvider
import com.jwlei.nebula.search.SearchTarget
import com.jwlei.nebula.search.WebSearchProvider
import com.jwlei.nebula.search.viewIntent
import com.jwlei.nebula.ui.theme.Styles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val WINDOW_HISTORY_LIMIT = 3

// Leave room for shortcuts and apps above the keyboard in the floating
// window (#662). Keep the full newest-first list for Clear all.
// Nebula: in either floating window, the one on the keyboard too.
internal fun LauncherPrefs.visibleRecentQueries(queries: List<String>): List<String> = when {
    !RecentSearches.kept(this) -> emptyList()
    search.searchWindowMode.floats -> queries.take(WINDOW_HISTORY_LIMIT)
    else -> queries
}

private fun LauncherViewModel.searchPrefs(): SearchPrefs = state.value.prefs.search

// The colours the search window is drawn from, for the key of what it wears.
private fun LauncherPrefs.colorKey(): List<Any> =
    colors.run { listOf(styleConfig, paletteSource, paletteSeed, accentColor, accentCustom) }

// Owns the global search overlay: ViewStub-lazy inflation, the orchestrator
// and its providers, the results adapter, and IME choreography. Launch paths
// route back through LauncherActivity so reveal animations and launch counts
// apply exactly as they do everywhere else.
class SearchController(
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    private val scope: CoroutineScope,
    private val onLaunchApp: (View?, LaunchableApp) -> Unit,
    private val onLaunchShortcut: (View?, SearchResult.Shortcut) -> Unit,
    // A link and the page to try when no app takes it; false when nothing
    // opened, and the search stays open.
    private val onOpenUri: (String, String?) -> Boolean,
    // The top hit's gear: the system App info page for the app.
    private val onAppInfo: (LaunchableApp) -> Unit = {},
    // Folder search (D3): cheap name hits, match-time icons, and the opener.
    private val folderHits: () -> List<com.jwlei.nebula.search.FolderSearchProvider.Hit> = { emptyList() },
    private val folderIcon: (com.jwlei.nebula.search.FolderSearchProvider.Hit) -> android.graphics.drawable.Drawable? = { null },
    private val onOpenFolder: (SearchResult.Folder) -> Unit = {},
    // Custom cards matched by name render as full cards; the activity builds
    // the binder so launches route (and hide the overlay) its way.
    private val cardBinder: CardViewBinder? = null,
    // The drawer's column count, which the app tiles share so they line up
    // with the drawer's grid in either orientation.
    private val drawerColumns: (() -> Int)? = null,
    // Match the drawer's icon size and row fit, including automatic rows.
    private val drawerTiles: (() -> AppDrawerAdapter.TileLook?)? = null,
    // The overlay has opened, full screen or as the inset window.
    private val onShown: (fullScreen: Boolean) -> Unit = {},
    // The overlay has closed.
    private val onHidden: () -> Unit = {},
    // Long-presses on an app, an app shortcut or a drawer folder in the
    // results, on either surface: the item's menu, and a drag to the home
    // screen.
    private val onAppLongPress: (View, LaunchableApp) -> Unit = { _, _ -> },
    private val onShortcutLongPress: (View, SearchResult.Shortcut) -> Unit = { _, _ -> },
    private val onFolderLongPress: (View, SearchResult.Folder) -> Unit = { _, _ -> },
    // The private space's row: its name while the phone has one, and its
    // icon. onOpenFolder opens it.
    private val privateSpaceLabel: () -> String? = { null },
    private val privateSpaceIcon: () -> android.graphics.drawable.Drawable? = { null }
) {

    // An app's menu rows a screen reader also gets as actions on it.
    var appActions: (LaunchableApp) -> List<IconAction> = { emptyList() }

    // A contact long-press offers Add to Home and a drag to a chosen cell.
    var onContactLongPress: (View, SearchResult.Contact) -> Unit = { _, _ -> }

    private var overlay: ViewSearchOverlayBinding? = null
    private var keyboardAsk: KeyboardAsk? = null
    private var overlaySurface: Surface? = null
    private var drawerSurface: Surface? = null
    private var appliedStyle: List<Any?>? = null
    private var suppressQueryEvents = false

    // Nebula: what is done to the home screen behind the floating window.
    var behind: SearchBackdrop? = null

    // What the drawer draws over an app's icon (badge, padlock, paused),
    // handed to the results on each styling; null, the paused grey alone.
    var decorateIcon: IconDecoration? = null

    // Nebula: and the mark of a hidden one, found by Find hidden apps in search.
    private fun decorated(icon: android.graphics.drawable.Drawable?, app: LaunchableApp) =
        decorateIcon?.invoke(icon, app)?.let { if (hiddenMarked(app)) HiddenMark.of(binding.root.context, it) else it }

    private fun hiddenMarked(app: LaunchableApp): Boolean =
        HiddenMark.inSearch(viewModel.state.value.prefs, viewModel.hiddenKey(app))

    // One place the results render. The drawer search is the search
    // window, so there are two: the overlay, and the app drawer's own field
    // with a results list standing in for the drawer's.
    private inner class Surface(
        val input: android.widget.EditText,
        val ghost: android.widget.TextView,
        val results: androidx.recyclerview.widget.RecyclerView,
        val cards: CardViewBinder?,
        // After an app or shortcut launch.
        private val onLaunched: () -> Unit,
        // After anything else that leaves search behind (a web search, a
        // contact, a folder, App info).
        private val onDismissed: () -> Unit,
        // What an empty query shows.
        val onEmptyQuery: (Surface) -> Unit
    ) {
        val speech = SearchSpeech()

        // A query that led somewhere is kept for the empty window's
        // Recent searches. Nebula: before the launch, as that closes the
        // drawer, which with animations off empties its field at once.
        fun launch(start: () -> Unit) {
            rememberQuery(input.text?.toString().orEmpty())
            start()
            onLaunched()
        }

        fun dismiss() {
            rememberQuery(input.text?.toString().orEmpty())
            onDismissed()
        }

        // Nebula: search stays open, and says so, when nothing opened.
        fun open(action: SearchResult.Action) {
            val context = binding.root.context
            // Nebula: the app it lands in may be private ("Open in" one).
            if (PackageLock.guardStart(context, action.intent, LockPrompt { action.app }) { open(action) }) return
            if (runLogged("open ${action.id}") { context.startActivity(action.intent) }.isSuccess) {
                dismiss()
            } else {
                PillToast.makeText(context, R.string.launch_failed, Toast.LENGTH_SHORT).show()
            }
        }

        var lastResults: List<SearchResult> = emptyList()
        var pendingDrawerSwap: (() -> Unit)? = null
        var appliedStyle: List<Any?>? = null

        // Nebula: the query an Enter is waiting on, until the slower
        // providers answer it (SearchOrchestrator.enterWaits).
        var enterQuery: String? = null

        // The prefs this session reads: the same for every search.
        fun prefs(): com.jwlei.nebula.data.LauncherPrefs = viewModel.state.value.prefs

        val topHitShortcuts = TopHitShortcuts(scope, viewModel.appCatalog()) {
            com.jwlei.nebula.data.ShortcutMenus.of(viewModel.state.value.prefs)
        }
        val orchestrator: SearchOrchestrator = buildOrchestrator(cards != null)
        val adapter: SearchResultsAdapter = adapterOn(results)

        // Nebula: the rows of the list over the results, for what stays
        // put there (the empty full-screen window's recents): the same rows,
        // taps and looks as the results'. None until a list is given (pin).
        var head: SearchResultsAdapter? = null
            private set

        fun pin(list: androidx.recyclerview.widget.RecyclerView) {
            head = adapterOn(list)
        }

        // Nebula: the rows from the field up, or from the top down.
        fun layOut(up: Boolean): Boolean {
            adapter.growsUp = up
            (results.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager)?.reverseLayout = up
            return up
        }

        // Both, for what is set on every row whichever list it is in.
        val adapters: List<SearchResultsAdapter> get() = listOfNotNull(adapter, head)

        private fun adapterOn(list: androidx.recyclerview.widget.RecyclerView): SearchResultsAdapter =
            SearchResultsAdapter(viewModel.appCatalog(), adapterCallbacks(this)) {
                viewModel.state.value.pausedApps
            }.also { created ->
                cards?.let(created::setCardBinder)
                created.onAction = ::open
                list.adapter = created
                list.itemAnimator = null
                list.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(list.context)
            }
    }

    // The app drawer's hand-off: it forwards its field's text and the IME's
    // search action, and shows the results list while a query is typed.
    interface DrawerSearch {
        fun query(text: String, onReady: () -> Unit = {})

        fun submit()
    }

    fun attachDrawer(
        input: android.widget.EditText,
        ghost: android.widget.TextView,
        results: androidx.recyclerview.widget.RecyclerView,
        cards: CardViewBinder?,
        afterLaunch: () -> Unit,
        dismiss: () -> Unit
    ): DrawerSearch {
        val surface = Surface(
            input, ghost, results, cards, afterLaunch, dismiss,
            onEmptyQuery = { it.adapter.clear() }
        )
        surface.adapter.showNoMatches = false
        drawerSurface = surface
        return object : DrawerSearch {
            override fun query(text: String, onReady: () -> Unit) {
                // The drawer hides its recent apps immediately after the first
                // query. Keep their icon position through subsequent keystrokes.
                val row = binding.drawerFrequentRow
                val up = surface.layOut(up = SearchGrowUp.inDrawer(viewModel.state.value.prefs))
                // Nebula: a row at the drawer's bottom has no place for them.
                val low = com.jwlei.nebula.data.TopRowPlace.atBottom(viewModel.state.value.prefs)
                if (text.isBlank() || up || low) {
                    surface.adapter.drawerIconTop = null
                } else if (row.isVisible && row.isLaidOut) {
                    val cell = row.getChildAt(0)
                    surface.adapter.drawerIconTop = cell?.let { row.top + it.top + it.paddingTop }
                }
                surface.pendingDrawerSwap = onReady.takeIf { text.isNotBlank() }
                // Nebula: another query's best result is in sight, however far
                // the last one's were scrolled.
                surface.results.scrollToPosition(0)
                onQueryChanged(surface, text)
            }

            override fun submit() = onSearchAction(surface)
        }
    }

    // Shared between the immediate tier and the shortcut provider, so both
    // agree on which apps matched.
    private val appProvider = AppSearchProvider(
        apps = { viewModel.searchableApps() },
        launchCounts = { viewModel.launchCounts() },
        readings = com.jwlei.nebula.search.LabelReadings.system()
    )

    var isOpen = false
        private set

    // The empty window's Recent searches, newest first; read when the
    // window opens (the store is read off the main thread).
    private var recentQueries: List<String> = emptyList()

    // The WINDOW card's picked tab (#590).
    private val appTab = SearchAppTabs.Choice(scope, viewModel)

    // Only while Recent searches is on (RecentSearches).
    private fun rememberQuery(query: String) {
        val trimmed = query.trim()
        val prefs = viewModel.state.value.prefs
        if (trimmed.isEmpty() || !RecentSearches.kept(prefs)) return
        viewModel.recordSearch(trimmed)
        recentQueries = (listOf(trimmed) + recentQueries.filterNot { it.equals(trimmed, ignoreCase = true) })
            .take(com.jwlei.nebula.data.LauncherPreferences.MAX_RECENT_SEARCHES)
    }

    private fun loadRecentQueries() {
        scope.launch {
            val loaded = viewModel.recentSearches()
            if (loaded == recentQueries) return@launch
            recentQueries = loaded
            if (isOpen && overlay?.searchInput?.text.isNullOrBlank()) showZeroState()
        }
    }

    private fun removeRecentQuery(query: String) {
        recentQueries = recentQueries - query
        scope.launch { viewModel.removeRecentSearch(query) }
        showZeroState()
    }

    private fun clearRecentQueries() {
        val cleared = recentQueries
        recentQueries = emptyList()
        scope.launch { cleared.forEach { viewModel.removeRecentSearch(it) } }
        showZeroState()
    }

    // A recent search tapped: typed back in, so its results are on screen.
    private fun runRecentQuery(query: String) {
        val input = overlay?.searchInput ?: return
        input.setText(query)
        input.setSelection(query.length)
    }

    // A pinned recent search lands here: open as usual, then type the query in
    // so the results are already on screen.
    fun open(query: String) {
        open()
        val ui = ensureInflated()
        ui.searchInput.setText(query)
        ui.searchInput.setSelection(query.length)
    }

    // from: the home screen's search bar, tapped to open it; null any other way.
    fun open(from: View? = null) {
        val ui = ensureInflated()
        applyStyle(ui)
        ui.searchInput.setSearchImeOptions(viewModel.state.value.prefs.search.searchPrivateKeyboard)
        if (isOpen) {
            ui.searchInput.requestFocus()
            return
        }
        isOpen = true
        onShown(!windowMode())
        showZeroState()
        loadRecentQueries()
        // From the top, where Recent searches sit, whatever was scrolled to
        // last time.
        ui.searchResults.scrollToPosition(0)
        ui.searchPinned.scrollToPosition(0)
        ui.root.visibility = View.VISIBLE
        val bar = from?.takeIf(::growsFrom)
        val ms = motionMs(if (bar != null) SearchBarGrowth.OPEN_MS else OPEN_MS)
        // The keyboard's ride owns it from here (SearchWindowRide).
        if (growsUp()) ui.root.translationY = 0f
        if (bar != null && ms > 0L) {
            barGrow?.open(bar, barCorner(), ms)
        } else {
            barGrow?.stop()
            motion().open(ui.root, ms)
        }
        if (windowMode()) behind?.show(viewModel.state.value.prefs, ms) else behind?.hide(0L)
        ui.searchInput.requestFocus()
        // Nebula: asked until the keyboard takes it (KeyboardAsk).
        keyboardAsk?.cancel()
        keyboardAsk = KeyboardAsk(ui.searchInput) { isOpen }.also { it.start() }
    }

    // Nebula: Back while the window is open: a typed query goes first, as
    // in the drawer (SearchBack), and the next Back closes the window.
    fun back() = SearchBack.back({ SearchBack.emptied(overlay?.searchInput?.text) }, ::hide)

    fun hide() {
        if (!isOpen) return
        isOpen = false
        keyboardAsk?.cancel()
        overlaySurface?.topHitShortcuts?.clear()
        overlaySurface?.enterQuery = null
        onHidden()
        val ui = overlay ?: return
        // And the next search says its count again, the same one too.
        overlaySurface?.let { it.orchestrator?.cancel(); it.speech.clear() }
        suppressQueryEvents = true
        ui.searchInput.text?.clear()
        suppressQueryEvents = false
        ui.searchGhost.text = null
        ui.searchInput.clearFocus()
        imm()?.hideSoftInputFromWindow(ui.searchInput.windowToken, 0)
        val gone: () -> Unit = { if (!isOpen) ui.root.visibility = View.GONE }
        val growMs = motionMs(SearchBarGrowth.CLOSE_MS)
        val intoBar = barGrow?.close(growsUp(), growMs, gone) == true
        val ms = if (intoBar) growMs else motionMs(CLOSE_MS)
        if (!intoBar) motion().close(ui.root, ms, gone)
        behind?.hide(ms)
    }

    // 0 with animations off: it is there, or gone, at once.
    private fun motionMs(base: Long): Long {
        val prefs = viewModel.state.value.prefs
        return if (Animations.enabled(prefs)) Animations.duration(prefs, base) else 0L
    }

    private fun motion(): SearchWindowMotion = when {
        !windowMode() -> SearchWindowMotion.SHEET
        growsUp() -> SearchWindowMotion.UP
        else -> SearchWindowMotion.DOWN
    }

    // Nebula: whether the window opens out of the home search bar tapped, as
    // its setting asks, or by its own motion: a full-screen one, or one whose
    // field is at the other end of the screen (SearchBarGrow.fits).
    private var barGrow: SearchBarGrow? = null

    private fun growsFrom(bar: View): Boolean =
        SearchWindowAnimation.of(viewModel.state.value.prefs) == SearchWindowAnimation.BAR &&
            windowMode() && barGrow?.fits(bar, growsUp()) == true

    private fun barCorner(): Float {
        val config = SearchBarConfig.decode(viewModel.searchPrefs().searchBarConfig).desktop
        return binding.root.dp(SearchBarHeight.corner(config, SearchBarHeight.of(binding.root.context, config)))
    }

    private fun windowMode(): Boolean = SearchWindowLook.mode(viewModel.state.value.prefs).floats

    // Nebula: the window stands on the keyboard, its field under its list,
    // and grows up as the list fills (SearchWindowMode.WINDOW_LOW).
    private fun growsUp(): Boolean = SearchWindowLook.growsUp(viewModel.state.value.prefs)

    // What the window that grows up stands on: the keyboard, or the screen's
    // foot, and its gap; kept from the last insets for a restyle before the
    // next.
    private var windowFootPx = 0

    // The keyboard's ride, and a taller cap for the list that waits for its
    // end: the keyboard going down frees its height at once, while the card
    // is still riding down with it, and a full list would reach over the
    // status bar meanwhile.
    private var ride: SearchWindowRide? = null
    private var laterCap: Int? = null

    // The window rotated or was resized. The tiles' columns follow the
    // drawer's, which follow the width, and a query's rows were cut to the
    // old count, so a surface showing results runs its query again.
    fun onWindowResized() {
        barGrow?.finish()
        overlaySurface?.appliedStyle = null
        drawerSurface?.appliedStyle = null
        // Nebula: the window's gaps follow the height (SearchWindowCard).
        overlay?.let(::applyStyle)
        refresh()
    }

    // What the results were made from has changed - an app hidden, renamed
    // or installed, a drawer folder renamed or refilled, often from one of
    // their own menus: a surface showing results runs its query again. Left
    // as they were, a renamed folder's row opened nothing (it goes by name).
    fun refresh() {
        // After a visibility or profile change, don't reuse the previous
        // query's shortcuts while the new set of apps is being searched.
        overlaySurface?.orchestrator?.cancel()
        drawerSurface?.orchestrator?.cancel()
        // Nebula: nor the top app's, one of which may just have been hidden.
        listOfNotNull(overlaySurface, drawerSurface).forEach { it.topHitShortcuts.clear() }
        overlaySurface?.let { surface ->
            if (isOpen) onQueryChanged(surface, surface.input.text?.toString().orEmpty())
        }
        drawerSurface?.let { surface ->
            val query = surface.input.text?.toString().orEmpty()
            if (query.isNotBlank()) onQueryChanged(surface, query)
        }
    }

    // Wallpaper-palette changes arrive without a prefs emission; drop the
    // guard so the next open re-resolves the surface.
    fun invalidateStyle() {
        appliedStyle = null
        overlaySurface?.appliedStyle = null
        drawerSurface?.appliedStyle = null
        overlay?.let(::applyStyle)
    }

    private fun ensureInflated(): ViewSearchOverlayBinding {
        overlay?.let { return it }
        val root = binding.searchStub.inflate()
        val ui = ViewSearchOverlayBinding.bind(root)
        overlay = ui
        root.visibility = View.GONE
        // Nebula: named once hidden, so TalkBack says it each time search opens.
        PaneTitles.name(root, binding.root.context.getString(R.string.settings_section_search))
        // The floating window's surroundings: a tap there closes search,
        // where before it reached the icons and dock left showing.
        binding.searchBackdrop.setOnClickListener { hide() }

        // The window is adjustNothing and edge-to-edge, so the panel pads
        // itself out of the system bars. The keyboard overlaps the panel, but
        // the results pad past it, so their last rows scroll up above it: a
        // list that nearly fits couldn't be dragged otherwise (#284, #594).
        // WINDOW mode's card starts below the
        // status bar (its top margin clears it, #560), and it is sized by its
        // list instead of the screen: the list is capped where the keyboard
        // (or the card's own bottom gap) begins, so a short list leaves a
        // short card (#456).
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            padPanel(ui, view, insets)
            insets
        }
        root.requestApplyInsets()
        // Nebula: the floating window grows out of its field's edge, and the
        // one on the keyboard rides it (SearchWindowMotion, SearchWindowRide).
        root.addOnLayoutChangeListener { card, _, _, _, _, _, _, _, _ ->
            card.pivotX = card.width / 2f
            card.pivotY = if (growsUp()) card.height.toFloat() else 0f
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            // While it shows, closing too: it fades out as the keyboard goes.
            val rides = SearchWindowRide(root, { growsUp() && root.isVisible }) {
                laterCap?.let { ui.searchResults.maxHeight = it }
                laterCap = null
            }
            ride = rides
            ViewCompat.setWindowInsetsAnimationCallback(root, rides)
        }

        barGrow = SearchBarGrow(ui) { ride?.shift ?: 0f }

        val surface = Surface(
            ui.searchInput, ui.searchGhost, ui.searchResults, cardBinder,
            onLaunched = ::hide, onDismissed = ::hide,
            onEmptyQuery = { showZeroState() }
        )
        surface.pin(ui.searchPinned)
        overlaySurface = surface
        surface.adapter.onAppTab = { tab ->
            appTab.pick(tab)
            showZeroState()
        }
        SearchWindowFit.onRowCountChange(surface.adapter) { fitWindowFoot(ui) }

        // A drag on the results scrolls them and leaves the keyboard up, as
        // the reference launcher's search does, so the rows past the
        // keyboard's top (the Search with engines last) are reached while
        // typing. Taking the keyboard down on a drag left them out of reach
        // until it was gone, and grew the card under the finger (#594).
        for (list in listOf(ui.searchResults, ui.searchPinned)) list.cutAtOwnEdges()

        ui.searchInput.doAfterTextChanged { text ->
            if (suppressQueryEvents) return@doAfterTextChanged
            val query = text?.toString().orEmpty()
            onQueryChanged(surface, query)
        }
        // Nebula: a hardware keyboard's Enter too (SearchKeys).
        ui.searchInput.setOnEditorActionListener { _, actionId, event ->
            SearchKeys.onEditorAction(actionId, event) { onSearchAction(surface) }
        }
        // Nebula: arrow keys through the results, Enter on the focused one.
        SearchKeys.attach(ui.searchInput, ui.searchResults, ui.searchPinned)
        // Nebula: a tap on the bar while the window goes back into it lands on
        // the field on its way out: search opens again, where the field would
        // take the keyboard and go.
        ui.searchInput.onTapWhile({ !isOpen }) { open(barGrow?.opener) }
        return ui
    }

    private fun buildOrchestrator(hasCards: Boolean): SearchOrchestrator {
        val context = binding.root.context
        val immediate = listOf(
            MathSearchProvider(),
            QuickActionProvider(context),
            appProvider,
            com.jwlei.nebula.search.FolderSearchProvider(folderHits, folderIcon),
            com.jwlei.nebula.search.PrivateSpaceSearchProvider(privateSpaceLabel, privateSpaceIcon),
            com.jwlei.nebula.search.LockedAppsSearchProvider.of(context, viewModel),
            com.jwlei.nebula.search.CardSearchProvider {
                PrivateCards.shown(viewModel.state.value.prefs, viewModel.feedCards())
            },
            WebSearchProvider(
                provider = { com.jwlei.nebula.search.WebEngine.of(viewModel.state.value.prefs) },
                chips = { SearchTarget.configured(viewModel.state.value.prefs) }
            )
        )
        val async = listOf(
            ShortcutSearchProvider(
                context = context,
                matchedApps = { query ->
                    appProvider.search(query).mapNotNull { (it as? SearchResult.App)?.app }
                        // Nebula: found as itself, in the apps.
                        .filterNot(com.jwlei.nebula.data.DrawerShortcuts::isOne)
                },
                userForSerial = { viewModel.appCatalog().userForSerial(it) },
                iconOf = { viewModel.appCatalog().shortcutIcon(it) },
                searchableApps = {
                    viewModel.searchableApps().filterNot(com.jwlei.nebula.data.DrawerShortcuts::isOne)
                },
                nonDefaultApps = { com.jwlei.nebula.search.NonDefaultApps.of(context.applicationContext) },
                homeShortcuts = {
                    viewModel.state.value.model.items.mapNotNullTo(HashSet(), ShortcutSearchProvider::homeKey)
                },
                menus = { com.jwlei.nebula.data.ShortcutMenus.of(viewModel.state.value.prefs) }
            ),
            PhoneSettingsProvider(context),
            // Nebula: "Open in <app>" for a site an installed app handles.
            com.jwlei.nebula.search.SiteAppProvider(context),
            ContactSearchProvider(context.applicationContext, { viewModel.searchPrefs().searchContactCards }) {
                ContactInApp.app(viewModel, it)
            }
        )
        return SearchOrchestrator(
            immediateProviders = immediate,
            asyncProviders = async,
            scope = scope,
            isEnabled = { id ->
                SearchSwitches.on(id, viewModel.state.value.prefs, hasCards)
            }
        )
    }

    private fun onQueryChanged(surface: Surface, query: String) {
        if (surface.enterQuery != query.trim()) surface.enterQuery = null
        if (query.isBlank()) {
            surface.orchestrator.cancel()
            surface.speech.clear()
            surface.topHitShortcuts.clear()
            surface.lastResults = emptyList()
            surface.ghost.text = null
            surface.onEmptyQuery(surface)
        } else {
            styleSurface(surface)
            // Autocomplete and Enter follow the new text immediately. The
            // provider footer must never occupy a pending shortcut's slot.
            fun preview(results: List<SearchResult>) {
                surface.lastResults = results
                showCompletion(surface, query, results)
            }
            val swap = surface.pendingDrawerSwap
            surface.orchestrator.search(query, onPreview = if (swap != null) ::preview else null) { results ->
                surface.pendingDrawerSwap = null
                preview(results)
                submitResults(surface, query.trim())
                swap?.invoke()
                // Nebula: said once every provider has answered. A web
                // search's row is always there, and is no match.
                if (surface.orchestrator.settled) {
                    surface.speech.found(surface.results, results.count { it !is SearchResult.Web })
                }
                // Nebula: an Enter that waited for the slower providers.
                if (surface.orchestrator.settled && surface.enterQuery == query.trim()) onSearchAction(surface)
            }
        }
    }

    private fun submitResults(surface: Surface, query: String) {
        val prefs = surface.prefs()
        // Nebula: "No matches" waits until the slower providers have answered.
        surface.adapter.settled = surface.orchestrator.settled
        // What stayed put over the empty window's list goes with it.
        surface.head?.clear()
        val oneRow = prefs.search.searchAppsOneRow
        surface.adapter.submitResults(surface.lastResults, query, topHit(surface, query), prefs, oneRow)
    }

    // The list's colors and column count, per surface and only when the
    // style actually changed: the plate's text and accent, and the POPUP
    // surface for cards (custom and the top hit), as in the feed.
    private fun styleSurface(surface: Surface) {
        val prefs = viewModel.state.value.prefs
        val columns = gridColumns()
        // Not in the key: the submit that follows every call rebinds the tiles.
        surface.adapters.forEach {
            it.tileLook = drawerTiles?.invoke()
            it.decorateIcon = ::decorated
            it.spokenName = { app -> HiddenMark.spoken(binding.root.context, app.label, hiddenMarked(app)) }
        }
        val key = listOf(
            prefs.colorKey(),
            prefs.labels.labelSize, prefs.labels.labelColor, prefs.labels.labelFont, prefs.labels.labelConfig, columns,
            // The drawer's text turns to the wallpaper's below a third opaque.
            prefs.drawer.drawerBgOpacity
        )
        if (key == surface.appliedStyle) return
        surface.appliedStyle = key
        // Nebula: the window's plate, denser where blur can't draw (BlurFallback).
        val styles = Styles.resolve(binding.root.context, prefs)
        surface.adapters.forEach {
            it.columns = columns
            SearchWindowLook.paintResults(it, surface.cards, styles)
        }
    }

    // Inline completion: the best match's remaining letters after the
    // caret, dimmed (SearchWindowLook.complete). Enter already launches it.
    private fun showCompletion(surface: Surface, query: String, results: List<SearchResult>) =
        SearchWindowLook.complete(surface.ghost, query, results)

    // Top hit: once the query is a few letters and the best match
    // starts with it, that app becomes a card carrying its own shortcuts.
    private fun topHit(surface: Surface, query: String): SearchResultsAdapter.TopHit? {
        // Nebula: accents aside, as the search itself matches (SearchTopHit).
        val app = (surface.lastResults.firstOrNull { it is SearchResult.App } as? SearchResult.App)?.app
            ?.takeIf { SearchTopHit.takes(it.label, query) && SearchTopHit.showsCard(viewModel.state.value.prefs) }
        // Nebula: none while they are switched off (SearchTopHit).
        val withShortcuts = SearchTopHit.showsShortcuts(viewModel.state.value.prefs)
        val shortcuts = surface.topHitShortcuts.forApp(app?.takeIf { withShortcuts }) {
            // An earlier card can finish loading while a new query is pending.
            if (surface.pendingDrawerSwap == null) submitResults(surface, surface.input.text.toString().trim())
        }
        return app?.let { SearchResultsAdapter.TopHit(it, shortcuts) }
    }

    // The app tiles follow the drawer's column setting; automatic means as
    // many 72dp cells as fit.
    private fun gridColumns(): Int {
        drawerColumns?.let { return it().coerceAtLeast(1) }
        val prefs = viewModel.state.value.prefs
        if (prefs.drawer.drawerColumns > 0) return prefs.drawer.drawerColumns
        val metrics = binding.root.resources.displayMetrics
        return (metrics.widthPixels / (72 * metrics.density)).toInt().coerceIn(3, 8)
    }

    // Enter opens the first result, else falls through to a web search - the
    // drawer's enter-to-launch feel, extended.
    private fun onSearchAction(surface: Surface) {
        val query = surface.input.text?.toString().orEmpty().trim()
        // Nebula: with nothing to open yet and the slower providers still to
        // answer, Enter waits for them (a contact, a setting, a shortcut)
        // rather than searching the web; the results callback runs it again.
        val waits = query.isNotEmpty() &&
            SearchOrchestrator.enterWaits(surface.lastResults, surface.orchestrator.settled)
        surface.enterQuery = if (waits) query else null
        if (query.isEmpty() || waits) return
        when (val first = SearchResult.firstOpenable(surface.lastResults)) {
            is SearchResult.App -> surface.launch { onLaunchApp(null, first.app) }
            is SearchResult.Folder -> {
                onOpenFolder(first)
                surface.dismiss()
            }
            is SearchResult.Action -> surface.open(first)
            is SearchResult.Shortcut -> surface.launch { onLaunchShortcut(null, first) }
            is SearchResult.Contact -> {
                openContact(first)
                surface.dismiss()
            }
            else -> {
                val prefs = surface.prefs()
                if (!prefs.search.searchWeb) return
                val engine = com.jwlei.nebula.search.WebEngine.of(prefs)
                if (onOpenUri(engine.searchUrl(query), null)) surface.dismiss()
            }
        }
    }

    private fun adapterCallbacks(surface: Surface) = SearchResultsAdapter.Callbacks(
        onApp = { view, app -> surface.launch { onLaunchApp(view, app) } },
        onShortcut = { view, shortcut -> surface.launch { onLaunchShortcut(view, shortcut) } },
        onContact = { contact ->
            openContact(contact)
            surface.dismiss()
        },
        onContactCall = { number ->
            start("dial contact", PhoneIntents.dial(number))
            surface.dismiss()
        },
        onContactMessage = { number ->
            start("message contact", ContactAction.message(number).intent())
            surface.dismiss()
        },
        onChip = { chip, query ->
            if (onOpenUri(chip.url(query), chip.fallbackUrl(query))) surface.dismiss()
        },
        onWeb = { web ->
            if (onOpenUri(web.provider.searchUrl(web.query), null)) surface.dismiss()
        },
        onCopyCalculation = binding.root.context::copyCalculation,
        onFrequentApp = { view, app -> surface.launch { onLaunchApp(view, app) } },
        onFolder = { folder ->
            onOpenFolder(folder)
            surface.dismiss()
        },
        onAppInfo = { app ->
            onAppInfo(app)
            surface.dismiss()
        },
        onAppLongPress = onAppLongPress,
        onShortcutLongPress = onShortcutLongPress,
        onFolderLongPress = onFolderLongPress,
        onRecent = ::runRecentQuery,
        onRemoveRecent = ::removeRecentQuery,
        onClearRecents = ::clearRecentQueries
    ).also {
        it.appActions = { app -> appActions(app) }
        it.onContactLongPress = { view, contact -> onContactLongPress(view, contact) }
        it.onContactInApp = { entry ->
            ContactInApp.open(binding.root.context, entry)
            surface.dismiss()
        }
    }

    // The empty search window: recent searches, suggested shortcuts, the
    // recently opened apps, then - under a hairline - the drawer's folders
    // and every app that isn't in one. The floating WINDOW card has the
    // Frequent, Recent and New/Updated tabs with two rows of apps in place
    // of the recent apps (#590), and stops there, as the reference's window
    // does: it is not a second drawer, and it stays the size of what it
    // shows (#456).
    private fun showZeroState() {
        val prefs = viewModel.state.value.prefs
        // Each list has its own switch (#368, #509); the store keeps the
        // queries, so turning Recent searches back on brings them back.
        // Suggested apps covers the tabs too.
        val tab = appTab.tab.takeIf { windowMode() && prefs.search.searchRecentApps }
        val frequent = if (prefs.search.searchRecentApps) viewModel.suggestedApps(tab, gridColumns()) else emptyList()
        val queries = prefs.visibleRecentQueries(recentQueries)
        // Suggested shortcuts are app shortcuts too: "Search app shortcuts"
        // off leaves them out (#510).
        val shortcuts = if (prefs.search.searchShortcuts) {
            SuggestedShortcuts.pills(viewModel)
        } else {
            emptyList()
        }
        // The apps are the drawer's All list's: every one, or all but those
        // left to their folders (AllList).
        // A folder inside another (#229) lives inside it too.
        val groups = if (windowMode()) {
            emptyList()
        } else {
            viewModel.drawerFolderGroups().filter { viewModel.drawerFolderHasContent(it) }
        }
        val inFolders = if (windowMode()) emptySet() else viewModel.leftToFolders()
        val nested = com.jwlei.nebula.data.TabFolders.nestedKeys(groups, viewModel::leavesMainList)
        val shown = groups.filterNot { com.jwlei.nebula.data.TabFolders.keyOf(it.id) in nested }
        val folders = shown.map { group ->
            SearchResult.Folder(
                itemId = null, groupId = group.id, label = group.name,
                icon = folderIcon(com.jwlei.nebula.search.FolderSearchProvider.Hit(null, group.id, group.name))
            )
        }
        val allApps = if (windowMode()) {
            emptyList()
        } else {
            com.jwlei.nebula.data.LabelOrder.sorted(
                viewModel.visibleApps().filterNot { viewModel.hiddenKey(it) in inFolders }
            ) { it.label }
        }
        val surface = overlaySurface ?: return
        styleSurface(surface)
        // Nebula: the full-screen window keeps its recents in place over
        // the line, and scrolls the list of every app under it. A floating
        // window has no such list, and is one list.
        val head = surface.head?.takeIf { !windowMode() }
        if (head == null) {
            surface.head?.clear()
            surface.adapter.submitZeroState(surface.prefs(), shortcuts, frequent, allApps, folders, queries, tab)
            return
        }
        head.submitZeroState(
            surface.prefs(), shortcuts, frequent, allApps, folders, queries,
            part = SearchResultsAdapter.ZeroPart.PINNED
        )
        surface.adapter.submitZeroState(
            surface.prefs(), shortcuts, frequent, allApps, folders, queries,
            part = SearchResultsAdapter.ZeroPart.SCROLLED
        )
    }

    // Nebula: the contacts app, dialer or messages app a contact's row
    // opens may be private: behind its lock, as its icon is.
    private fun openContact(contact: SearchResult.Contact) = start("open contact", contact.viewIntent())

    private fun start(what: String, intent: Intent) {
        val context = binding.root.context
        if (PackageLock.guardStart(context, intent) { start(what, intent) }) return
        runLogged(what) { context.startActivity(intent) }
    }

    private fun padPanel(ui: ViewSearchOverlayBinding, view: View, insets: WindowInsetsCompat) {
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        // The panel keeps its surface out to the window edges; the field
        // and the results sit in a centred column on a wide screen.
        val gutter = WideScreen.gutterPx(
            view.context, view.resources.displayMetrics.widthPixels - bars.left - bars.right
        )
        val density = view.resources.displayMetrics.density
        val imeHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        if (windowMode()) {
            padWindow(ui, view, bars, gutter, imeHeight)
            return
        }
        // Navigation buttons (tappableElement; 0 for a gesture handle)
        // get a strip of the panel to themselves, so results never
        // scroll behind them (#324); a handle has the results run under it.
        val nav = bars.bottom
        val buttons = insets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom.coerceIn(0, nav)
        view.setPadding(bars.left + gutter, bars.top, bars.right + gutter, buttons)
        val covered = (maxOf(nav, imeHeight) - buttons).coerceAtLeast(0)
        ui.searchResults.maxHeight = BoundedRecyclerView.NO_CAP
        ui.searchResults.setPadding(0, 0, 0, (RESULTS_FOOT_DP * density).toInt() + covered)
        // Nebula: its rows fade out under the line and at the foot, as the drawer's.
        ui.searchResults.fadeEdges(covered)
        // Nebula: what stays put leaves the list under it a few rows of the
        // screen, over the keyboard too: past that it scrolls in its place.
        val screen = (view.parent as? View)?.height?.takeIf { it > 0 } ?: view.resources.displayMetrics.heightPixels
        val taken = bars.top + buttons + covered + ((pillDp() + PINNED_LEAVES_DP) * density).toInt()
        ui.searchPinned.maxHeight = (screen - taken).coerceAtLeast(0)
    }

    // WINDOW mode's card is sized by its list, which is capped where the
    // keyboard (or the card's own bottom gap) begins. The one that grows up
    // stands on the keyboard instead, by its bottom margin, and is capped
    // where the status bar ends.
    private fun padWindow(
        ui: ViewSearchOverlayBinding,
        view: View,
        bars: androidx.core.graphics.Insets,
        gutter: Int,
        imeHeight: Int
    ) {
        val density = view.resources.displayMetrics.density
        val up = growsUp()
        val panelTop = SearchWindowCard.topPx(view)
        val gap = (WINDOW_IME_GAP_DP * density).toInt()
        view.setPadding(bars.left + gutter, 0, bars.right + gutter, 0)
        ui.searchResults.fadeEdges(null)
        val reserve = if (up) {
            maxOf(bars.bottom, imeHeight) + gap
        } else {
            maxOf(SearchWindowCard.bottomPx(view), imeHeight + gap)
        }
        if (up) standOn(view, reserve)
        val head = if (up) maxOf(panelTop, bars.top + gap) else SearchWindowFit.placeTop(view, panelTop, bars.top)
        val pill = (pillDp() * density).toInt()
        val screen = (view.parent as? View)?.height?.takeIf { it > 0 }
            ?: view.resources.displayMetrics.heightPixels
        val cap = (screen - head - pill - reserve).coerceAtLeast(0)
        // Taller while the card still rides the keyboard down: at its end.
        val capped = ui.searchResults.maxHeight
        val grows = capped != BoundedRecyclerView.NO_CAP && cap > capped
        laterCap = cap.takeIf { up && grows && ride?.busy == true }
        if (laterCap == null) ui.searchResults.maxHeight = cap
        fitWindowFoot(ui)
    }

    // Nebula: the room the field takes, at the home bar's height.
    private fun pillDp(): Float =
        SearchFieldLook.heightDp(binding.root.context, viewModel.state.value.prefs) + PILL_GAPS_DP

    private fun standOn(view: View, foot: Int) {
        windowFootPx = foot
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (params.bottomMargin == foot) return
        params.bottomMargin = foot
        view.layoutParams = params
    }

    private fun fitWindowFoot(ui: ViewSearchOverlayBinding) {
        if (!windowMode()) return
        val foot = binding.root.dp(WINDOW_FOOT_DP).toInt()
        // Nebula: the window that grows up ends over its list, not under it.
        if (growsUp()) {
            ui.searchResults.setPadding(0, foot, 0, 0)
        } else {
            SearchWindowFit.fitFoot(ui.searchResults, ui.searchPill, foot)
        }
    }

    private fun applyStyle(ui: ViewSearchOverlayBinding) {
        val prefs = viewModel.state.value.prefs
        val key = listOf(
            prefs.search.searchBarConfig, prefs.icons.themedIcons,
            prefs.colorKey(),
            prefs.labels.labelSize, prefs.labels.labelColor, prefs.labels.labelFont, prefs.search.searchWindowMode,
            prefs.search.searchWindowHint, prefs.drawer.drawerBgOpacity, SearchWindowCard.topPx(ui.root)
        )
        if (key == appliedStyle) return
        appliedStyle = key
        val styles = Styles.resolve(binding.root.context, prefs)
        // Search window: the plate and the pill on it (SearchWindowLook).
        val windowMode = windowMode()
        val up = growsUp()
        SearchWindowLook.arrange(ui, up)
        SearchWindowCard.place(ui, windowMode, up, windowFootPx)
        SearchWindowLook.paint(ui, prefs, styles, windowMode)
        overlaySurface?.let { surface ->
            surface.layOut(up)
            surface.appliedStyle = null
            styleSurface(surface)
        }
    }

    private fun imm(): InputMethodManager? =
        binding.root.context.getSystemService(InputMethodManager::class.java)

    private companion object {
        // The window's fade and rise in, and out: a little quicker than a
        // panel's (Motion.MEDIUM_MS), as it comes under a finger already
        // typing.
        const val OPEN_MS = 160L
        const val CLOSE_MS = 140L

        // The gaps over and under the field together (space_sm, space_xs).
        const val PILL_GAPS_DP = 12f

        // The least of the full-screen window the list of every app keeps
        // under what stays put over it: two rows of apps, about.
        const val PINNED_LEAVES_DP = 200f
        // WINDOW mode's floating card: the gap it keeps above the keyboard.
        const val WINDOW_IME_GAP_DP = 8f
        const val WINDOW_FOOT_DP = 8f
        const val RESULTS_FOOT_DP = 24f
    }
}
