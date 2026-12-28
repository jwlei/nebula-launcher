package com.supernova.launcher.ui.settings.preview

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.search.Calculator
import com.supernova.launcher.search.LetterTileDrawable
import com.supernova.launcher.search.PhoneSettingsProvider
import com.supernova.launcher.search.QuickActionProvider
import com.supernova.launcher.search.SearchResult
import com.supernova.launcher.search.WebEngine
import com.supernova.launcher.ui.CardViewBinder
import com.supernova.launcher.ui.CustomCardEditorSheet
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SearchAppTab
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchResultsAdapter
import com.supernova.launcher.ui.SearchTopHit
import com.supernova.launcher.ui.SuggestedShortcuts
import com.supernova.launcher.ui.TopHitShortcuts

// Nebula: what the Search page's preview puts in the real results list
// (SearchPreview): a query typed, with a result of each kind its switches
// let in, or the empty window's lists. The apps, their shortcuts and the
// feed's card are the phone's own; the rest are the demo strings.
internal object SearchPreviewSamples {

    // Two rows of tiles, so Apps in one row shows what it takes away.
    private const val APP_ROWS = 2
    private const val RECENT_QUERIES = 2

    class Typed(val query: String, val results: List<SearchResult>, val topHit: SearchResultsAdapter.TopHit?)

    // Taps on the preview go nowhere (SearchPreview takes them first).
    fun callbacks() = SearchResultsAdapter.Callbacks(
        onApp = { _, _ -> },
        onShortcut = { _, _ -> },
        onContact = {},
        onContactCall = {},
        onContactMessage = {},
        onChip = { _, _ -> },
        onWeb = {},
        onCopyCalculation = {},
        onFrequentApp = { _, _ -> },
        onFolder = {},
        onAppInfo = {}
    )

    // The feed's cards as the window binds them, with no menu
    // (CustomCardEditorSheet's preview does the same).
    fun cardBinder(viewModel: LauncherViewModel) = CardViewBinder(
        CardViewBinder.Callbacks(
            onLaunchTarget = { _, _, _ -> },
            widgetView = { null },
            iconForTarget = { CustomCardEditorSheet.iconForTarget(viewModel, it) },
            labelForTarget = { CustomCardEditorSheet.labelForTarget(viewModel, it) },
            onMenu = null
        )
    )

    // The first letters of an app's name, which make it the top hit, and a
    // result of each kind that is switched on.
    fun typed(context: Context, viewModel: LauncherViewModel, prefs: LauncherPrefs, columns: Int): Typed? {
        val apps = viewModel.visibleApps()
        val hit = apps.firstOrNull { it.label.length > SearchTopHit.MIN_CHARS } ?: return null
        val query = hit.label.take(SearchTopHit.MIN_CHARS)
        val results = buildList {
            if (prefs.searchCalculator) add(calculation(context))
            add(SearchResult.App(hit, listOf(query.indices)))
            apps.filter { it != hit }.take(columns * APP_ROWS).mapTo(this) { SearchResult.App(it) }
            // Another app's shortcut: the top hit's card lists its own.
            addAll(others(context, viewModel, prefs, apps.firstOrNull { it.packageName != hit.packageName } ?: hit))
            addAll(asked(context, prefs))
            if (prefs.searchWeb) add(SearchResult.Web(query, WebEngine.of(prefs)))
        }
        val own = if (SearchTopHit.showsShortcuts(prefs)) {
            TopHitShortcuts.read(viewModel.appCatalog(), hit)
        } else {
            emptyList()
        }
        val carded = SearchTopHit.takes(hit.label, query) && SearchTopHit.showsCard(prefs)
        return Typed(query, results, SearchResultsAdapter.TopHit(hit, own).takeIf { carded })
    }

    // The empty window's lists, each as its switch has it. The sample
    // recent searches are app names: what is typed there is the user's.
    class Empty(
        val shortcuts: List<SuggestedShortcuts.Pill>,
        val frequent: List<LaunchableApp>,
        val recents: List<String>,
        val allApps: List<LaunchableApp>
    )

    // tab: the floating window's, null for the row of recent apps.
    fun empty(
        viewModel: LauncherViewModel,
        prefs: LauncherPrefs,
        columns: Int,
        immersive: Boolean,
        tab: SearchAppTab?
    ): Empty {
        val apps = viewModel.visibleApps()
        return Empty(
            shortcuts = if (prefs.searchShortcuts) SuggestedShortcuts.pills(viewModel) else emptyList(),
            frequent = if (prefs.searchRecentApps) viewModel.suggestedApps(tab, columns) else emptyList(),
            recents = if (com.supernova.launcher.ui.RecentSearches.kept(prefs)) {
                apps.take(RECENT_QUERIES).map { it.label.lowercase() }
            } else {
                emptyList()
            },
            // Every app under them full screen; a few rows of them here.
            allApps = if (immersive) apps.take(columns * APP_ROWS) else emptyList()
        )
    }

    private fun calculation(context: Context): SearchResult.Calculation {
        val demo = context.getString(R.string.search_demo_calc)
        val expression = demo.substringBefore(" =")
        val shown = Calculator.evaluate(expression)?.display ?: demo.removePrefix(expression).trim()
        return SearchResult.Calculation(expression, shown)
    }

    // Quick actions' timer and a page of the phone's settings, from the real
    // providers: none where the phone has no app for it, as in search.
    private fun asked(context: Context, prefs: LauncherPrefs): List<SearchResult> = buildList {
        val finds = SearchBarConfig.decode(prefs.searchBarConfig).finds
        if (finds.actions) {
            val timer = context.getString(R.string.quick_words_timer).substringBefore(',').trim()
            addAll(QuickActionProvider(context).search("$timer $SAMPLE_MINUTES"))
        }
        if (finds.phoneSettings) {
            addAll(PhoneSettingsProvider(context).search(context.getString(R.string.phone_bluetooth)).take(1))
        }
    }

    // A feed card, a folder, an app's shortcut and a contact, in the order
    // the list puts them.
    private fun others(
        context: Context,
        viewModel: LauncherViewModel,
        prefs: LauncherPrefs,
        app: LaunchableApp
    ): List<SearchResult> = buildList {
        if (prefs.searchCards) {
            viewModel.feedCards().firstOrNull { it.enabled && it.name.isNotBlank() }?.let { add(SearchResult.Card(it)) }
        }
        if (prefs.searchFolders) {
            add(SearchResult.Folder(null, SAMPLE_ID, context.getString(R.string.search_demo_folder), null))
        }
        if (prefs.searchShortcuts) {
            val label = context.getString(R.string.search_demo_shortcut)
            val icon = viewModel.appCatalog().iconFor(app)
            add(SearchResult.Shortcut(app.packageName, SAMPLE_ID, label, app.userSerial, icon, appName = app.label))
        }
        if (prefs.searchContacts) {
            val name = context.getString(R.string.search_demo_contact)
            // With a number, a card's call and message buttons show; it is
            // never said or dialled here.
            val number = "".takeIf { prefs.searchContactCards }
            add(SearchResult.Contact(0L, SAMPLE_ID, name, LetterTileDrawable(name.first()), number))
        }
    }

    private const val SAMPLE_MINUTES = 5
    private const val SAMPLE_ID = "settings-preview"
}
