package com.supernova.launcher.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.AppCatalog
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PausedApps
import com.supernova.launcher.databinding.ItemDrawerAppBinding
import com.supernova.launcher.databinding.ItemSearchCalcBinding
import com.supernova.launcher.databinding.ItemSearchDividerBinding
import com.supernova.launcher.databinding.ItemSearchHeaderBinding
import com.supernova.launcher.databinding.ItemSearchRowBinding
import com.supernova.launcher.databinding.ItemSearchTopHitBinding
import com.supernova.launcher.search.SearchTarget
import com.supernova.launcher.search.SearchResult
import com.supernova.launcher.ui.theme.Contrast
import kotlin.math.roundToInt

// Nebula: what is drawn over an app's icon where it shows - its badge, a
// private app's padlock, the paused grey (ItemIcons.withBadge).
typealias IconDecoration = (Drawable?, LaunchableApp) -> Drawable?

// The search window's list. Empty query: suggested-shortcut
// pills, the recently opened apps, a hairline, then the drawer's folders and
// every app as a grid. With a query: a calculation, the top hit as a card (its shortcuts as
// pills), the other app matches as grid tiles with the matched letters
// bold, then cards/folders/shortcuts/contacts rows, and always
// "Search with" and the provider marks at the end. Queries produce small
// lists, so every submit is a full rebind (the item animator is off).
class SearchResultsAdapter(
    private val appCatalog: AppCatalog,
    private val callbacks: Callbacks,
    // The paused apps, which show greyed.
    private val pausedApps: () -> PausedApps = { PausedApps() }
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // Nebula: set, an app looks the same here as in the drawer. Unset (the
    // settings' preview), the paused grey alone.
    var decorateIcon: IconDecoration? = null

    private fun decorated(icon: Drawable?, app: LaunchableApp): Drawable? =
        decorateIcon?.invoke(icon, app)
            ?: PausedIcon.of(icon, pausedApps().isPaused(app.userSerial, app.packageName))

    private fun iconFor(app: LaunchableApp) = decorated(appCatalog.iconFor(app), app)

    // Nebula: a grid tile's icon as the drawer binds it (AppDrawerAdapter's
    // bindIcon): a cached one at once, a missing one rendered on the icon
    // thread. The empty window's grid holds every app, and rendering them
    // on the bind held up opening search.
    private fun bindIcon(view: android.widget.ImageView, app: LaunchableApp) {
        val key = "${app.userSerial}/${app.packageName}/${app.className}"
        val cached = appCatalog.cachedIcon(app)
        if (cached == null && view.getTag(R.id.tag_icon_app) != key) view.setImageDrawable(null)
        view.setTag(R.id.tag_icon_app, key)
        if (cached != null) {
            view.setImageDrawable(decorated(cached, app))
            return
        }
        com.supernova.launcher.data.IconThread.render(appCatalog, app) { icon ->
            if (view.getTag(R.id.tag_icon_app) == key) {
                view.setImageDrawable(decorated(appCatalog.cachedIcon(app) ?: icon, app))
            }
        }
    }

    class Callbacks(
        val onApp: (View, LaunchableApp) -> Unit,
        val onShortcut: (View, SearchResult.Shortcut) -> Unit,
        val onContact: (SearchResult.Contact) -> Unit,
        val onContactCall: (String) -> Unit,
        val onContactMessage: (String) -> Unit,
        val onChip: (SearchTarget, String) -> Unit,
        val onWeb: (SearchResult.Web) -> Unit,
        val onCopyCalculation: (String) -> Unit,
        val onFrequentApp: (View, LaunchableApp) -> Unit,
        val onFolder: (SearchResult.Folder) -> Unit,
        // The top hit's gear.
        val onAppInfo: (LaunchableApp) -> Unit,
        // Long-presses on an app, an app shortcut, or a drawer folder: the
        // item's menu, and a drag to the home screen. The view is the one to
        // lift the picture from and to anchor the menu on.
        val onAppLongPress: (View, LaunchableApp) -> Unit = { _, _ -> },
        val onShortcutLongPress: (View, SearchResult.Shortcut) -> Unit = { _, _ -> },
        val onFolderLongPress: (View, SearchResult.Folder) -> Unit = { _, _ -> },
        // The empty window's Recent searches: a tap runs one again, a
        // long-press forgets it, the header's Clear forgets them all.
        val onRecent: (String) -> Unit = {},
        val onRemoveRecent: (String) -> Unit = {},
        val onClearRecents: () -> Unit = {}
    ) {
        // An app's menu rows a screen reader also gets as actions on it.
        var appActions: (LaunchableApp) -> List<IconAction> = { emptyList() }
        var onContactLongPress: (View, SearchResult.Contact) -> Unit = { _, _ -> }
        var onContactInApp: (SearchResult.Contact.InApp) -> Unit = {}
    }

    // The best match, shown as a card with the app's own shortcuts.
    class TopHit(val app: LaunchableApp, val shortcuts: List<SearchResult.Shortcut>)

    private sealed interface Row {
        data class Result(val result: SearchResult, val sectionStart: Boolean = false) : Row
        data class Header(@StringRes val title: Int) : Row
        data class Frequent(val apps: List<LaunchableApp>) : Row
        // The WINDOW card's tabs: the picked one and its apps.
        data class AppTabs(val tab: SearchAppTab, val apps: List<LaunchableApp>) : Row
        data class Shortcuts(val pills: List<SuggestedShortcuts.Pill>) : Row
        object Divider : Row
        // Tiles; each app carries the matched ranges to embolden (none in
        // the zero state's list, which leads with the drawer's folders).
        data class AppGrid(
            val apps: List<SearchResult.App>,
            val folders: List<SearchResult.Folder> = emptyList()
        ) : Row
        data class Top(val hit: TopHit) : Row
        data class ProviderIcons(val query: String) : Row
        object RecentHeader : Row
        data class Recent(val query: String) : Row
    }

    // Provider marks are raw app icons, so they go through the same renderer
    // every other icon does rather than drawing unshaped.
    private var iconRenderer: com.supernova.launcher.data.IconRenderer? = null

    // Custom cards render through the shared binder, whose callbacks the
    // controller wires to launch-and-hide. Card rows are skipped until set.
    private var cardBinder: CardViewBinder? = null

    fun setCardBinder(binder: CardViewBinder) {
        cardBinder = binder
    }

    private fun renderer(context: android.content.Context): com.supernova.launcher.data.IconRenderer =
        iconRenderer ?: com.supernova.launcher.data.IconRenderer(context).also { iconRenderer = it }

    private val rows = mutableListOf<Row>()
    // Stable ids: a list re-submitted as the slower providers answer keeps
    // the rows it already showed, attached, instead of recycling every one.
    // A tile the finger is holding stays the same view, so its long-press
    // still fires, and one already long-pressed keeps its place on screen.
    private val rowIds = mutableListOf<Long>()
    private val stableIds = mutableMapOf<String, Long>()
    // The prefs of the latest submit, read by the rows it built. Taken on
    // every submit, never kept from setAppearance: that runs only when the
    // colours change, so a provider-chip or label change waited for a
    // restart (#484).
    private var prefs: LauncherPrefs? = null
    private var accentColor: Int = 0
    private var textColor: Int = 0
    private var cardColor: Int = 0
    private var cardTextColor: Int = 0

    // Grid columns for the app tiles; the controller derives it from the
    // drawer's column setting.
    var columns: Int = 4
    // The drawer's scaled icon box and row fit.
    var tileLook: AppDrawerAdapter.TileLook? = null
    var drawerIconTop: Int? = null

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = rowIds[position]

    // Nebula: the window that stands on the keyboard: its list is laid out
    // from the bottom up, so a header goes after the rows it names.
    var growsUp = false

    // The rows answer a query, best first: its grid then fills from the
    // field's side too. The empty field's list of every app reads from the
    // top, as a list does.
    private var ranked = false
        set(value) {
            // Nebula: from the top as the lines of every app give way to a
            // query's rows, or come back: the list keeps its place by a
            // row's number, so scrolled to the fourth line it would show the
            // results from the fourth down.
            if (field != value) list?.scrollToPosition(0)
            field = value
        }

    // Nebula: the list these rows are in, which keeps a screenful of lines.
    private var list: RecyclerView? = null

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        list = recyclerView
        recyclerView.recycledViewPool.setMaxRecycledViews(TYPE_GRID, SearchLines.SPARE)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        list = null
    }

    private fun rowsSubmitted() {
        if (growsUp) {
            val turned = SearchGrowUp.headersLast(
                rows,
                header = { it is Row.Header || it === Row.RecentHeader },
                named = { it is Row.Recent || it is Row.ProviderIcons }
            )
            rows.clear()
            rows.addAll(turned)
        }
        notifyRowsChanged()
    }

    // Every submit ends here: one id per row, from what the row shows, made
    // unique within the list.
    private fun notifyRowsChanged() {
        rowIds.clear()
        val seen = mutableMapOf<String, Int>()
        rows.forEach { row ->
            val base = rowKey(row)
            val n = seen.merge(base, 1, Int::plus) ?: 1
            val key = if (n == 1) base else "$base#$n"
            rowIds.add(stableIds.getOrPut(key) { stableIds.size.toLong() })
        }
        notifyDataSetChanged()
    }

    private fun rowKey(row: Row): String = when (row) {
        is Row.Header -> "header/${row.title}"
        is Row.Frequent -> "frequent"
        is Row.AppTabs -> "app-tabs"
        is Row.Shortcuts -> "suggested"
        Row.Divider -> "divider"
        is Row.AppGrid -> "grid"
        is Row.Top -> "top"
        is Row.ProviderIcons -> "providers"
        Row.RecentHeader -> "recent-header"
        is Row.Recent -> "recent/${row.query}"
        is Row.Result -> when (val result = row.result) {
            is SearchResult.Calculation -> "calc"
            is SearchResult.Card -> "card/${result.card.id}"
            is SearchResult.Action -> "action/${result.id}"
            is SearchResult.Folder -> "folder/${result.itemId}/${result.groupId}"
            is SearchResult.Shortcut -> "shortcut/${result.userSerial}/${result.packageName}/${result.shortcutId}"
            is SearchResult.Contact -> "contact/${result.contactId}"
            is SearchResult.App -> "app/${result.app.userSerial}/${result.app.packageName}/${result.app.className}"
            is SearchResult.Web -> "web"
            is SearchResult.ProviderChips -> "chips"
        }
    }

    // Plate text/accent and the card plate follow the active style; called
    // by the controller when it (re)applies the surface style.
    // textPicked: the plate's style picked its text colour, which then
    // wins over the Label color on the app tiles' labels.
    fun setAppearance(accent: Int, text: Int, cardSurface: Int, cardText: Int, textPicked: Boolean = false) {
        accentColor = accent
        textColor = text
        cardColor = cardSurface
        cardTextColor = cardText
        this.textPicked = textPicked
    }

    private var textPicked = false

    // Nebula: an app tile's label colour, the plate's text under the Label
    // color as a drawer tile's is (labelColorOn).
    private fun tileLabelColor(): Int = labelColorOn(textColor, textPicked, prefs?.labelColor.orEmpty())

    // Nebula: the recents row's cells as the grid under it draws its tiles, as
    // the drawer's own recents row does (DrawerController.frequentRowSizes).
    // Without the drawer's rows, the tiles' own icon box. Labels stay shown
    // with the drawer's off, as the tiles' do here.
    private fun frequentLook(density: Float): FrequentAppsRowView.CellLook? {
        val prefs = prefs ?: return null
        val look = tileLook
        val iconPx = look?.let { (it.iconPx * it.fit.iconScale).roundToInt() }
            ?: (AppDrawerAdapter.TILE_ICON_DP * density).roundToInt()
        val labelScale = look?.fit?.labelScale ?: 1f
        return FrequentAppsRowView.CellLook(iconPx.coerceAtLeast(1)) { label ->
            LabelStyler.apply(label, prefs, onWallpaper = false, context = LabelContext.SEARCH)
            label.setTextColor(tileLabelColor())
            if (labelScale != 1f) {
                label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, label.textSize * labelScale)
            }
        }
    }

    // Nebula: a quick action or a page of the phone's settings, tapped.
    var onAction: (SearchResult.Action) -> Unit = {}

    // A tab over the WINDOW card's apps picked (#590).
    var onAppTab: (SearchAppTab) -> Unit = {}

    // False for the app drawer's list: a query matching nothing there goes
    // straight to "Search with".
    var showNoMatches = true

    // Nebula: false while slower providers may still add rows (a contact, a
    // setting): "No matches" waits for them rather than flashing.
    var settled = true

    // oneRowApps: the app tiles are capped to a single grid row.
    fun submitResults(
        results: List<SearchResult>,
        query: String,
        topHit: TopHit?,
        prefs: LauncherPrefs,
        oneRowApps: Boolean = false
    ) {
        ranked = true
        this.prefs = prefs
        rows.clear()
        results.filterIsInstance<SearchResult.Calculation>().mapTo(rows) { Row.Result(it) }
        val (asked, pages) = results.filterIsInstance<SearchResult.Action>().partition { it.quick }
        asked.mapTo(rows) { Row.Result(it) }
        if (topHit != null) rows.add(Row.Top(topHit))
        val apps = results.filterIsInstance<SearchResult.App>()
            .filter { it.app != topHit?.app }
            .let { if (oneRowApps) it.take(columns) else it }
        if (apps.isNotEmpty()) rows.add(Row.AppGrid(apps))
        results.filterIsInstance<SearchResult.Card>().mapTo(rows) { Row.Result(it) }
        results.filterIsInstance<SearchResult.Folder>().mapTo(rows) { Row.Result(it) }
        pages.mapTo(rows) { Row.Result(it) }
        // The card already lists the top hit's shortcuts. Nebula: or is set to
        // hide them, and then they are not to turn up down here instead.
        results.filterIsInstance<SearchResult.Shortcut>()
            .filter { topHit == null || it.packageName != topHit.app.packageName }
            .mapIndexedTo(rows) { index, shortcut -> Row.Result(shortcut, sectionStart = index == 0) }
        results.filterIsInstance<SearchResult.Contact>().mapTo(rows) { Row.Result(it) }
        // Nothing on the phone matched: said, above the ways to search on.
        // Nebula: with web search off, in the drawer too: nothing else would show.
        val saysSo = showNoMatches || !prefs.searchWeb
        if (rows.isEmpty() && settled && saysSo) {
            rows.add(Row.Header(R.string.search_no_matches))
        }
        // Every query ends with the providers; the web engine leads them.
        // With every provider off it's the web engine alone, as a plain row.
        // Only Google has a mark among them, so another engine keeps its row,
        // as Google does while its mark is left out (SearchMarks.marksEngine).
        val webRows = results.filterIsInstance<SearchResult.Web>().map { Row.Result(it) }
        if (SearchMarks.hasProviders(prefs)) {
            if (!SearchMarks.marksEngine(prefs)) rows.addAll(webRows)
            rows.add(Row.Header(R.string.search_with))
            rows.add(Row.ProviderIcons(query))
        } else {
            rows.addAll(webRows)
        }
        rowsSubmitted()
    }

    // An embedded surface with an empty query shows nothing of its own.
    fun clear() {
        if (rows.isEmpty()) return
        rows.clear()
        notifyRowsChanged()
    }

    // The current prefs ride with every submit so the rows can't go stale (#484).
    @Suppress("LongParameterList")
    fun submitZeroState(
        prefs: LauncherPrefs,
        shortcuts: List<SuggestedShortcuts.Pill>,
        frequentApps: List<LaunchableApp>,
        allApps: List<LaunchableApp>,
        folders: List<SearchResult.Folder> = emptyList(),
        recents: List<String> = emptyList(),
        // The WINDOW card's tabs, in place of the frequent row; null for none.
        appTab: SearchAppTab? = null,
        part: ZeroPart = ZeroPart.WHOLE
    ) {
        ranked = false
        this.prefs = prefs
        rows.clear()
        if (part != ZeroPart.SCROLLED) {
            if (recents.isNotEmpty()) {
                rows.add(Row.RecentHeader)
                recents.mapTo(rows) { Row.Recent(it) }
            }
            if (shortcuts.isNotEmpty()) rows.add(Row.Shortcuts(shortcuts))
            if (appTab != null) {
                rows.add(Row.AppTabs(appTab, frequentApps))
            } else if (frequentApps.isNotEmpty()) {
                rows.add(Row.Frequent(frequentApps))
            }
        }
        if (allApps.isNotEmpty() || folders.isNotEmpty()) {
            if (part != ZeroPart.SCROLLED) rows.add(Row.Divider)
            // Nebula: a row for each line of icons (SearchLines).
            if (part != ZeroPart.PINNED) {
                SearchLines.cut(folders, allApps.map { SearchResult.App(it) }, columns)
                    .mapTo(rows) { Row.AppGrid(it.apps, it.folders) }
            }
        }
        rowsSubmitted()
    }

    // Nebula: the empty window in one list, or in two: what stays put over
    // the line (the line too), and the list of every app that scrolls under it.
    enum class ZeroPart { WHOLE, PINNED, SCROLLED }

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int = when (val row = rows[position]) {
        is Row.Header -> TYPE_HEADER
        is Row.Frequent -> TYPE_FREQUENT
        is Row.AppTabs -> TYPE_APP_TABS
        is Row.Shortcuts -> TYPE_SHORTCUTS
        Row.Divider -> TYPE_DIVIDER
        is Row.AppGrid -> TYPE_GRID
        is Row.Top -> TYPE_TOP
        is Row.ProviderIcons -> TYPE_PROVIDER_ICONS
        Row.RecentHeader -> TYPE_RECENT_HEADER
        is Row.Recent -> TYPE_ROW
        is Row.Result -> resultType(row.result)
    }

    private fun resultType(result: SearchResult): Int = when (result) {
        is SearchResult.Calculation -> TYPE_CALC
        is SearchResult.Card -> TYPE_CARD
        else -> TYPE_ROW
    }

    private fun fullWidth(view: View): View = view.apply {
        layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val density = parent.resources.displayMetrics.density
        return when (viewType) {
            TYPE_CALC -> CalcHolder(ItemSearchCalcBinding.inflate(inflater, parent, false))
            TYPE_CARD -> CardHolder(
                com.supernova.launcher.databinding.ItemFeedCustomBinding.inflate(inflater, parent, false)
            )
            TYPE_TOP -> TopHitHolder(ItemSearchTopHitBinding.inflate(inflater, parent, false))
            TYPE_HEADER -> HeaderHolder(ItemSearchHeaderBinding.inflate(inflater, parent, false))
            TYPE_RECENT_HEADER -> recentHeader(parent)
            TYPE_DIVIDER -> DividerHolder(ItemSearchDividerBinding.inflate(inflater, parent, false))
            TYPE_GRID -> GridHolder(fullWidth(SearchGridView(parent.context)) as SearchGridView)
            TYPE_SHORTCUTS -> ShortcutsHolder(fullWidth(FlowLayout(parent.context).apply {
                maxLines = 1
                setPadding((16 * density).toInt(), (4 * density).toInt(), (16 * density).toInt(), 0)
            }) as FlowLayout)
            TYPE_PROVIDER_ICONS -> ProviderIconsHolder(fullWidth(SearchMarksView(parent.context)) as SearchMarksView)
            TYPE_FREQUENT -> FrequentHolder(fullWidth(FrequentAppsRowView(parent.context)) as FrequentAppsRowView)
            TYPE_APP_TABS -> AppTabsHolder(fullWidth(SearchAppTabsView(parent.context)) as SearchAppTabsView)
            else -> RowHolder(ItemSearchRowBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val row = rows[position]
        if (holder is RowHolder) {
            val view = holder.itemView
            val starts = row is Row.Result && row.sectionStart
            val gap = if (starts) view.resources.getDimensionPixelSize(R.dimen.space_ms) else 0
            // Nebula: a list that grows up has the rows before it underneath.
            (view.layoutParams as ViewGroup.MarginLayoutParams).apply {
                topMargin = if (growsUp) 0 else gap
                bottomMargin = if (growsUp) gap else 0
            }
        }
        when (row) {
            is Row.Header -> (holder as HeaderHolder).bind(row.title)
            is Row.Frequent -> (holder as FrequentHolder).bind(row.apps)
            is Row.AppTabs -> (holder as AppTabsHolder).bind(row)
            is Row.Shortcuts -> (holder as ShortcutsHolder).bind(row.pills)
            is Row.ProviderIcons -> (holder as ProviderIconsHolder).bind(row.query)
            Row.RecentHeader -> (holder as RecentHeaderHolder).bind()
            is Row.Recent -> (holder as RowHolder).bindRecent(row.query)
            Row.Divider -> (holder as DividerHolder).bind()
            is Row.AppGrid -> (holder as GridHolder).bind(row.apps, row.folders, position == 0)
            is Row.Top -> (holder as TopHitHolder).bind(row.hit)
            is Row.Result -> when (val result = row.result) {
                is SearchResult.Calculation -> (holder as CalcHolder).bind(result)
                is SearchResult.Shortcut -> (holder as RowHolder).bindShortcut(result)
                is SearchResult.Contact -> (holder as RowHolder).bindContact(result)
                is SearchResult.Folder -> (holder as RowHolder).bindFolder(result)
                is SearchResult.Action -> (holder as RowHolder).bindAction(result)
                is SearchResult.Card -> (holder as CardHolder).bind(result)
                is SearchResult.Web -> (holder as RowHolder).bindWeb(result)
                is SearchResult.App, is SearchResult.ProviderChips -> Unit
            }
        }
    }

    // The letters the matcher hit, in bold, to show why a
    // tile is there.
    private fun highlighted(label: String, ranges: List<IntRange>): CharSequence {
        if (ranges.isEmpty()) return label
        val spannable = SpannableString(label)
        for (range in ranges) {
            val start = range.first.coerceIn(0, label.length)
            val end = (range.last + 1).coerceIn(start, label.length)
            if (end > start) {
                spannable.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return spannable
    }

    // The best match as a card: launches on tap, App info from the gear,
    // and the app's shortcuts as the same pills the cards use.
    private inner class TopHitHolder(
        private val binding: ItemSearchTopHitBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        // What the pills were last built from: the slower providers re-submit
        // the same top hit, and pills rebuilt then took a held one, and its
        // long-press, out from under the finger.
        private var pillsKey: List<Any>? = null

        private val plate = binding.root.background.mutate() as GradientDrawable
        private var appliedText: Int? = null
        private var pillColor = 0

        fun bind(hit: TopHit) {
            val context = binding.root.context
            if (appliedText != cardTextColor) {
                appliedText = cardTextColor
                // Follow the resolved card text so custom themes invert the fills too.
                pillColor = Contrast.readableOn(cardTextColor, Color.BLACK, Color.WHITE)
                val line = ColorUtils.setAlphaComponent(cardTextColor, TOP_HIT_LINE_ALPHA)
                plate.setColor(ColorUtils.setAlphaComponent(pillColor, TOP_HIT_FILL_ALPHA))
                plate.setStroke(binding.topHitDivider.layoutParams.height, line)
                binding.topHitDivider.setBackgroundColor(line)
                binding.root.foreground = PressScale.ripple(cardTextColor, plate.cornerRadius)
            }
            tileLook?.let { look ->
                binding.topHitIcon.layoutParams = binding.topHitIcon.layoutParams.apply {
                    width = look.drawnIconPx
                    height = width
                }
            }
            binding.topHitIcon.setImageDrawable(iconFor(hit.app))
            // Hidden while it was dragged; the holder comes back for the next
            // query.
            binding.topHitIcon.alpha = 1f
            binding.topHitLabel.text = hit.app.label
            binding.topHitLabel.setTextColor(cardTextColor)
            binding.topHitInfo.imageTintList = ColorStateList.valueOf(cardTextColor)
            binding.topHitInfo.setOnClickListener { callbacks.onAppInfo(hit.app) }
            binding.root.contentDescription = hit.app.label
            // Nebula: the launch finds the icon in the row and grows from it
            // (LaunchIcon).
            binding.root.setOnClickListener { callbacks.onApp(binding.topHitRow, hit.app) }
            // Long-press lifts the icon, not the card: the menu opens under it and
            // the icon alone leaves the row while it is dragged.
            binding.root.setOnLongClickListener {
                callbacks.onAppLongPress(binding.topHitIcon, hit.app)
                true
            }
            IconActions.attach(binding.root) { callbacks.appActions(hit.app) }
            val flow = binding.topHitShortcuts
            val key = hit.shortcuts.map { listOf(it.userSerial, it.packageName, it.shortcutId, it.label) } +
                cardTextColor
            if (key != pillsKey || flow.childCount != hit.shortcuts.size) {
                pillsKey = key
                flow.removeAllViews()
                hit.shortcuts.forEach { shortcut ->
                    flow.addView(
                        CardViewBinder.pill(
                            context, shortcut.icon, shortcut.label, cardTextColor,
                            onLongPress = { view -> callbacks.onShortcutLongPress(view, shortcut) }
                        ) { view ->
                            callbacks.onShortcut(view, shortcut)
                        }.apply {
                            backgroundTintList = ColorStateList.valueOf(pillColor)
                        }
                    )
                }
            }
            // A pill dragged out was hidden for the drag.
            for (i in 0 until flow.childCount) flow.getChildAt(i).alpha = 1f
            val hasShortcuts = hit.shortcuts.isNotEmpty()
            binding.topHitDivider.visibility = if (hasShortcuts) View.VISIBLE else View.GONE
            flow.visibility = if (hasShortcuts) View.VISIBLE else View.GONE
        }
    }

    // App tiles, the drawer's own cell, in a fixed-column grid.
    private inner class GridHolder(private val grid: SearchGridView) : RecyclerView.ViewHolder(grid) {
        fun bind(apps: List<SearchResult.App>, folders: List<SearchResult.Folder>, first: Boolean) {
            grid.columns = columns
            grid.bottomUp = growsUp && ranked
            grid.iconSizePx = tileLook?.drawnIconPx ?: 0
            // The tiles already there are bound again rather than replaced
            // (see rowIds): one taken out from under a finger took its
            // long-press with it.
            val count = folders.size + apps.size
            if (grid.childCount > count) grid.removeViews(count, grid.childCount - count)
            val inflater = LayoutInflater.from(grid.context)
            while (grid.childCount < count) {
                val tile = ItemDrawerAppBinding.inflate(inflater, grid, false)
                PressScale.attachIcon(tile.appIcon)
                grid.addView(tile.root)
            }
            folders.forEachIndexed { index, folder ->
                val tile = ItemDrawerAppBinding.bind(grid.getChildAt(index))
                tile.root.alpha = 1f
                // An app's icon still rendering for this tile doesn't land here.
                tile.appIcon.setTag(R.id.tag_icon_app, null)
                if (folder.icon != null) {
                    tile.appIcon.setImageDrawable(folder.icon)
                } else {
                    tile.appIcon.setImageResource(R.drawable.ic_folder)
                }
                prefs?.let {
                    LabelStyler.apply(tile.appLabel, it, onWallpaper = false, context = LabelContext.SEARCH)
                }
                tile.appLabel.text = folder.label
                tile.appLabel.setTextColor(tileLabelColor())
                fitTile(tile)
                tile.root.contentDescription = grid.context.folderDescription(folder.label)
                tile.root.setOnClickListener { callbacks.onFolder(folder) }
                tile.root.setOnLongClickListener {
                    callbacks.onFolderLongPress(it, folder)
                    true
                }
                // Nebula: the tile may have been an app's, further down.
                IconActions.attach(tile.root) { emptyList() }
            }
            apps.forEachIndexed { index, result ->
                val app = result.app
                val tile = ItemDrawerAppBinding.bind(grid.getChildAt(folders.size + index))
                // Hidden while it was dragged.
                tile.root.alpha = 1f
                bindIcon(tile.appIcon, app)
                prefs?.let {
                    LabelStyler.apply(tile.appLabel, it, onWallpaper = false, context = LabelContext.SEARCH)
                }
                tile.appLabel.text = highlighted(app.label, result.highlight)
                // Shown whatever the drawer's Labels or the app's Hide label
                // say: the matched letters are what a result is read by.
                tile.appLabel.setTextColor(tileLabelColor())
                fitTile(tile)
                tile.root.contentDescription = app.label
                tile.root.setOnClickListener { callbacks.onApp(it, app) }
                tile.root.setOnLongClickListener {
                    callbacks.onAppLongPress(it, app)
                    true
                }
                IconActions.attach(tile.root) { callbacks.appActions(app) }
            }
            alignGrid(if (first) drawerIconTop else null)
        }

        private fun alignGrid(target: Int?) {
            val side = grid.dp(gridSideDp())
            val tileTop = tileLook?.fit?.paddingPx ?: grid.dp(AppDrawerAdapter.TILE_PADDING_V_DP)
            val top = ((target ?: tileTop) - tileTop).coerceAtLeast(0)
            grid.setPadding(side, top, side, 0)
            // With fixed rows, extra height normally centers the tile. Keep
            // the leading icons at the measured inset when replacing recents.
            if (target != null && (tileLook?.rowPx ?: 0) > 0) {
                for (i in 0 until minOf(columns, grid.childCount)) {
                    (grid.getChildAt(i) as IconTileLayout).gravity = android.view.Gravity.CENTER_HORIZONTAL
                }
            }
        }
    }

    // A tile in the drawer's row and fit, or back at its own height. The
    // icon stays inside this grid's cell, which a windowed search makes
    // narrower than the drawer's.
    private fun fitTile(tile: ItemDrawerAppBinding) {
        val density = tile.root.resources.displayMetrics.density
        val look = tileLook
        if (look == null) {
            val pad = (AppDrawerAdapter.TILE_PADDING_V_DP * density).toInt()
            val icon = (AppDrawerAdapter.TILE_ICON_DP * density).roundToInt()
            DrawerTileFit.apply(tile, 0, icon, DrawerTileFit.of(0, pad, 0, 0))
            return
        }
        // Centred, not from the drawer's shared top: that is measured from the
        // drawer's tiles, which may have no labels, and these always do.
        DrawerTileFit.apply(tile, look.rowPx, look.iconPx, look.fit.copy(topPx = null))
    }

    private inner class ShortcutsHolder(private val flow: FlowLayout) : RecyclerView.ViewHolder(flow) {
        fun bind(pills: List<SuggestedShortcuts.Pill>) {
            flow.removeAllViews()
            pills.forEach { pill ->
                val shortcut = SearchResult.Shortcut(
                    pill.packageName, pill.shortcutId, pill.label, pill.userSerial, pill.icon
                )
                flow.addView(
                    CardViewBinder.pill(
                        flow.context, pill.icon, pill.label, textColor,
                        onLongPress = { view -> callbacks.onShortcutLongPress(view, shortcut) }
                    ) { view ->
                        callbacks.onShortcut(view, shortcut)
                    }
                )
            }
        }
    }

    private inner class DividerHolder(
        private val binding: ItemSearchDividerBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind() {
            binding.searchDivider.setBackgroundColor((0x4D shl 24) or (textColor and 0xFFFFFF))
        }
    }

    // A matched custom card, drawn exactly as the feed draws it. The card's
    // own margins give it the same rhythm as the feed list.
    private inner class CardHolder(
        private val binding: com.supernova.launcher.databinding.ItemFeedCustomBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            val density = binding.root.resources.displayMetrics.density
            (binding.root.layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
                leftMargin = (16 * density).toInt()
                rightMargin = (16 * density).toInt()
            }
        }

        fun bind(result: SearchResult.Card) {
            val binder = cardBinder ?: return
            binder.bind(binding, result.card)
        }
    }

    private inner class CalcHolder(
        private val binding: ItemSearchCalcBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(result: SearchResult.Calculation) {
            // On the cards' colours, as the top hit is: the theme's text
            // could vanish on a restyled panel.
            // Until a style is applied the layout's own colours stand.
            binding.calcExpression.text = result.expression
            binding.calcResult.text = result.display
            if (cardTextColor != 0) {
                (binding.root.background?.mutate() as? android.graphics.drawable.GradientDrawable)?.setColor(cardColor)
                binding.calcExpression.setTextColor(
                    androidx.core.graphics.ColorUtils.setAlphaComponent(cardTextColor, CALC_EXPRESSION_ALPHA)
                )
                binding.calcResult.setTextColor(cardTextColor)
            }
            // Nebula: the answer alone, not its "=" (Calculator.answer).
            binding.root.setOnClickListener {
                callbacks.onCopyCalculation(com.supernova.launcher.search.Calculator.answer(result.display))
            }
        }
    }

    private inner class RowHolder(
        private val binding: ItemSearchRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // Nebula: the label as the layout makes it. A shortcut's row takes
        // the labels' size, font and shadow; a row of another kind bound to
        // this holder after it goes back to these.
        private val labelSizePx = binding.resultLabel.textSize
        private val labelTypeface: Typeface? = binding.resultLabel.typeface

        // The colour the row's ripple was made in, null while it has none
        // of its own (the layout's, or focus_icon on an icon row).
        private var rippleColor: Int? = null
        private var focusOnly = false

        // iconRow: an app's shortcut or a folder, which presses as a drawer
        // list row does - its icon scales (PressScale.attachIcon) and the
        // row only shows focus and hover (focus_icon). Any other row (a
        // contact, an action, a recent query, the web) ripples in the
        // plate's text colour, which reads on a light plate as on a dark one.
        private fun reset(iconRow: Boolean = false, isShortcut: Boolean = false) {
            binding.root.alignment = if (isShortcut) gridAlignment(binding.root) else null
            // Hidden while it was dragged.
            binding.root.alpha = 1f
            // A row of another kind was named here: without a name of its
            // own this one would be read out as that one.
            binding.root.contentDescription = null
            ViewCompat.replaceAccessibilityAction(
                binding.root, AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK, null, null
            )
            binding.resultLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, labelSizePx)
            binding.resultLabel.typeface = labelTypeface
            binding.resultLabel.setShadowLayer(0f, 0f, 0f, 0)
            // A row that stays the same kind, in the same colour, keeps a
            // ripple under way.
            if (iconRow && !focusOnly) {
                binding.root.foreground = AppCompatResources.getDrawable(binding.root.context, R.drawable.focus_icon)
                focusOnly = true
                rippleColor = null
            }
            if (!iconRow && rippleColor != textColor) {
                val radius = ROW_RIPPLE_CORNER_DP * binding.root.resources.displayMetrics.density
                binding.root.foreground = PressScale.ripple(textColor, radius)
                focusOnly = false
                rippleColor = textColor
            }
            if (iconRow && binding.resultIcon.stateListAnimator == null) {
                PressScale.attachIcon(binding.resultIcon)
            } else if (!iconRow && binding.resultIcon.stateListAnimator != null) {
                binding.resultIcon.stateListAnimator = null
                binding.resultIcon.scaleX = 1f
                binding.resultIcon.scaleY = 1f
            }
            ImageViewCompat.setImageTintList(binding.resultIcon, null)
            binding.resultLabel.setTextColor(textColor)
            binding.resultApp.visibility = View.GONE
            binding.root.setOnLongClickListener(null)
            binding.root.isLongClickable = false
            // Contact-card action buttons from a previous bind (D4).
            val root = binding.root as ViewGroup
            (root.childCount - 1 downTo 0).forEach { index ->
                if (root.getChildAt(index).tag == ACTION_TAG) root.removeViewAt(index)
            }
        }

        fun bindShortcut(shortcut: SearchResult.Shortcut) {
            reset(iconRow = true, isShortcut = true)
            binding.resultIcon.setImageDrawable(shortcut.icon)
            binding.resultLabel.text = shortcut.label
            // The drawer's labels, as the app tiles beside it have.
            prefs?.let {
                LabelStyler.apply(binding.resultLabel, it, onWallpaper = false, context = LabelContext.SEARCH)
            }
            binding.resultLabel.setTextColor(textColor)
            // Its app under the label: the same chat often comes from
            // several apps under the same name (#361).
            val appName = shortcut.appName?.takeIf { it.isNotBlank() }
            binding.resultApp.text = appName
            binding.resultApp.setTextColor(
                androidx.core.graphics.ColorUtils.setAlphaComponent(textColor, APP_NAME_ALPHA)
            )
            binding.resultApp.visibility = if (appName != null) View.VISIBLE else View.GONE
            binding.root.contentDescription = listOfNotNull(shortcut.label, appName).joinToString(", ")
            binding.root.setOnClickListener { callbacks.onShortcut(it, shortcut) }
            binding.root.setOnLongClickListener {
                callbacks.onShortcutLongPress(it, shortcut)
                true
            }
        }

        fun bindAction(action: SearchResult.Action) {
            reset()
            binding.resultIcon.setImageResource(action.icon)
            tintIcon()
            binding.resultLabel.text = action.label
            binding.resultApp.text = action.detail
            binding.resultApp.setTextColor(
                androidx.core.graphics.ColorUtils.setAlphaComponent(textColor, APP_NAME_ALPHA)
            )
            binding.resultApp.visibility = if (action.detail != null) View.VISIBLE else View.GONE
            binding.root.contentDescription = listOfNotNull(action.label, action.detail).joinToString(", ")
            binding.root.setOnClickListener { onAction(action) }
        }

        fun bindContact(contact: SearchResult.Contact) {
            reset()
            binding.resultIcon.setImageDrawable(contact.photo)
            binding.resultLabel.text = contact.name
            binding.root.contentDescription = contact.name
            binding.root.setOnClickListener { callbacks.onContact(contact) }
            binding.root.setOnLongClickListener {
                callbacks.onContactLongPress(it, contact)
                true
            }
            // Card view (D4): call/message actions when a number is known.
            contact.phoneNumber?.let { number ->
                addActionButton(R.drawable.ic_action_phone, R.string.contact_call) {
                    callbacks.onContactCall(number)
                }
                addActionButton(R.drawable.ic_action_message, R.string.contact_message) {
                    callbacks.onContactMessage(contact.normalizedNumber ?: number)
                }
            }
            // Nebula: a chat in another app, under that app's icon.
            contact.chats.forEach { entry ->
                val context = binding.root.context
                addActionButton(
                    R.drawable.ic_action_message, context.getString(R.string.search_open_in_app, entry.app.label)
                ) { callbacks.onContactInApp(entry) }.apply {
                    imageTintList = null
                    scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                    val inset = context.dp(IN_APP_INSET_DP)
                    setPadding(inset, inset, inset, inset)
                    setImageDrawable(null)
                    bindIcon(this, entry.app)
                }
            }
        }

        // Appends a tinted, borderless action to the row's end; reset() must
        // remove these before the holder is reused.
        private fun addActionButton(iconRes: Int, labelRes: Int, onClick: () -> Unit) {
            addActionButton(iconRes, binding.root.context.getString(labelRes), onClick)
        }

        private fun addActionButton(iconRes: Int, label: String, onClick: () -> Unit): android.widget.ImageButton {
            val context = binding.root.context
            val button = android.widget.ImageButton(context).apply {
                tag = ACTION_TAG
                setImageResource(iconRes)
                background = PressScale.borderlessRipple(context)
                PressScale.attach(this)
                contentDescription = label
                imageTintList = ColorStateList.valueOf(accentColor)
                setOnClickListener { onClick() }
            }
            val size = (40 * context.resources.displayMetrics.density).toInt()
            (binding.root as ViewGroup).addView(button, ViewGroup.LayoutParams(size, size))
            return button
        }

        fun bindRecent(query: String) {
            reset()
            binding.resultIcon.setImageResource(R.drawable.ic_history)
            tintIcon()
            binding.resultLabel.text = query
            binding.root.contentDescription =
                binding.root.context.getString(R.string.search_recent_desc, query)
            binding.root.setOnClickListener { callbacks.onRecent(query) }
            binding.root.setOnLongClickListener {
                callbacks.onRemoveRecent(query)
                true
            }
            // The hold takes it out of the list, which nothing else says.
            ViewCompat.replaceAccessibilityAction(
                binding.root,
                AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK,
                binding.root.context.getString(R.string.remove),
                null
            )
        }

        fun bindWeb(web: SearchResult.Web) {
            reset()
            binding.resultIcon.setImageResource(R.drawable.ic_search)
            tintIcon()
            binding.resultLabel.text =
                binding.root.context.getString(R.string.search_web_for, web.provider.name, web.query)
            binding.root.setOnClickListener { callbacks.onWeb(web) }
        }

        fun bindFolder(folder: SearchResult.Folder) {
            reset(iconRow = true)
            if (folder.icon != null) {
                binding.resultIcon.setImageDrawable(folder.icon)
            } else {
                binding.resultIcon.setImageResource(R.drawable.ic_folder)
                tintIcon()
            }
            binding.resultLabel.text = folder.label
            binding.root.contentDescription = if (folder.opensCard) {
                folder.label
            } else {
                binding.root.context.folderDescription(folder.label)
            }
            binding.root.setOnClickListener { callbacks.onFolder(folder) }
            // A drawer folder is a drawer icon: its menu, and a drag home.
            // A home-screen folder is already on the home screen.
            if (folder.groupId != null) {
                binding.root.setOnLongClickListener {
                    callbacks.onFolderLongPress(it, folder)
                    true
                }
            }
        }


        private fun tintIcon() {
            ImageViewCompat.setImageTintList(binding.resultIcon, ColorStateList.valueOf(textColor))
        }
    }

    // "Recent searches", with a Clear button at its end in the accent.
    private inner class RecentHeaderHolder(
        private val row: android.widget.LinearLayout,
        private val title: android.widget.TextView,
        private val clear: android.widget.TextView
    ) : RecyclerView.ViewHolder(row) {
        fun bind() {
            title.setTextColor(textColor)
            clear.setTextColor(accentColor)
            clear.setOnClickListener { callbacks.onClearRecents() }
        }
    }

    // The header's own label, as item_search_header draws it, and Clear.
    private fun recentHeader(parent: ViewGroup): RecentHeaderHolder {
        val context = parent.context
        val inflater = LayoutInflater.from(context)
        val title = ItemSearchHeaderBinding.inflate(inflater, parent, false).headerLabel.apply {
            setText(R.string.search_recent_header)
            layoutParams = android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val side = context.resources.getDimensionPixelSize(R.dimen.space_md)
        val clear = android.widget.TextView(context).apply {
            setText(R.string.search_recent_clear)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(R.dimen.text_body))
            gravity = android.view.Gravity.CENTER
            minHeight = context.resources.getDimensionPixelSize(R.dimen.touch_min)
            setPadding(side, 0, side, 0)
            val ripple = android.util.TypedValue()
            context.theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)
            setBackgroundResource(ripple.resourceId)
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = side / 2 }
        }
        val row = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.BOTTOM
            addView(title)
            addView(clear)
        }
        fullWidth(row)
        return RecentHeaderHolder(row, title, clear)
    }

    private inner class HeaderHolder(
        private val binding: ItemSearchHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(@StringRes title: Int) {
            binding.headerLabel.setText(title)
            binding.headerLabel.setTextColor(textColor)
        }
    }

    // Brand marks for the configured providers, the web engine first so a web
    // search stays reachable even when Google is not one of the chips.
    private inner class ProviderIconsHolder(
        private val view: SearchMarksView
    ) : RecyclerView.ViewHolder(view) {
        fun bind(query: String) {
            view.bindProviders(
                SearchMarks.entries(view.context, prefs, renderer(view.context), accentColor) { chip ->
                    callbacks.onChip(chip, query)
                },
                gridAlignment(view)
            )
        }
    }

    // The labelled frequent row, its cells as the grid's tiles under it.
    private inner class FrequentHolder(
        private val view: FrequentAppsRowView
    ) : RecyclerView.ViewHolder(view) {
        fun bind(apps: List<LaunchableApp>) {
            view.bindLabeled(
                apps.map(::appEntry), textColor, columns, gridSideDp(),
                frequentLook(view.resources.displayMetrics.density)
            )
        }
    }

    // The WINDOW card's tabs and the picked tab's two rows.
    private inner class AppTabsHolder(
        private val view: SearchAppTabsView
    ) : RecyclerView.ViewHolder(view) {
        fun bind(row: Row.AppTabs) {
            view.onPick = { onAppTab(it) }
            view.bind(
                row.tab, row.apps.map(::appEntry), columns, textColor, accentColor, gridSideDp(),
                frequentLook(view.resources.displayMetrics.density)
            )
        }
    }

    // An app's cell in those rows: a tap opens it, a long-press is its menu.
    private fun appEntry(app: LaunchableApp) = FrequentAppsRowView.Entry(
        app.label, iconFor(app),
        onLongPress = { anchor -> callbacks.onAppLongPress(anchor, app) }
    ) { anchor ->
        callbacks.onFrequentApp(anchor, app)
    }.apply { actions = { callbacks.appActions(app) } }

    // The app grid's sides, and the frequent row's that lines up with it.
    private fun gridAlignment(view: View) =
        SearchGridAlignment(columns, view.dp(gridSideDp()), tileLook?.drawnIconPx ?: 0)

    private fun gridSideDp(): Int = prefs?.drawerPaddingH ?: 0

    private companion object {
        const val ACTION_TAG = "contact-action"

        // An app's icon in the room of a contact's button, near the size of the
        // two glyphs beside it.
        const val IN_APP_INSET_DP = 7
        const val TYPE_ROW = 0
        const val TYPE_CALC = 1
        const val TYPE_HEADER = 3
        const val TYPE_FREQUENT = 4
        const val TYPE_PROVIDER_ICONS = 5
        const val TYPE_CARD = 6
        const val TYPE_TOP = 7
        const val TYPE_GRID = 8
        const val TYPE_SHORTCUTS = 9
        const val TYPE_DIVIDER = 10
        const val TYPE_RECENT_HEADER = 11
        const val TYPE_APP_TABS = 12
        // The calculator's expression, a step back from its result.
        const val CALC_EXPRESSION_ALPHA = 0xB3
        private const val TOP_HIT_LINE_ALPHA = 0x33
        private const val TOP_HIT_FILL_ALPHA = 0x4D
        private const val APP_NAME_ALPHA = 0xB3
        // A plain row's ripple corners, as ripple_icon's.
        private const val ROW_RIPPLE_CORNER_DP = 12f
    }
}
