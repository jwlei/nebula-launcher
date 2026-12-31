package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import androidx.core.graphics.ColorUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.databinding.ItemWidgetPickerHeaderBinding
import com.jwlei.nebula.databinding.ItemWidgetPickerRowBinding
import com.jwlei.nebula.databinding.ItemWidgetPickerShortcutBinding

// Add list: collapsible per-app cards, each expanding into a two-column
// grid of widget previews, or on the Shortcuts tab into the app's shortcut
// rows.
class WidgetPickerAdapter(
    private val onPickWidget: (AppWidgetProviderInfo) -> Unit,
    private val onPickShortcut: (ShortcutTarget) -> Unit,
    // Long-press on a preview: the host may pick the widget up and drag it
    // to a spot (the in-activity add sheet does; a dialog picker cannot, its
    // touches live in another window). Returns whether it took the press.
    private val onDragWidget: ((AppWidgetProviderInfo, View) -> Boolean)? = null,
    // The same for a shortcut row, lifted by its icon; its flow then runs
    // for the cell it is dropped on.
    private val onDragShortcut: ((ShortcutTarget, View) -> Boolean)? = null
): RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // What rows are made from, when not the list's own context: the
    // in-activity sheet's (WidgetPickerSheet.readableContext).
    var inflationContext: Context? = null

    // Nebula: the settings pages' colours (PickerLook), which both hosts set.
    var look: PickerLook? = null
        @SuppressLint("NotifyDataSetChanged") // Every row wears it.
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    var groups: List<WidgetPickerGroup> = emptyList()
        private set
    private var query: String = ""
    // Packages currently expanded. A single-app picker (the popup "Widgets"
    // row) starts fully expanded; the general picker starts collapsed.
    private val expanded = mutableSetOf<String>()
    private var startExpanded = false

    // Which kind the list shows; an app with none of it is left out.
    var tab: WidgetPickerTab = WidgetPickerTab.WIDGETS
        set(value) {
            if (field == value) return
            field = value
            rebuild()
        }

    // Told on every submit which tabs have anything in them.
    var onTabsOffered: (List<WidgetPickerTab>) -> Unit = {}

    private val flat = mutableListOf<WidgetPickerEntry>()
    private val previews = WidgetPickerPreviews()

    // Each app's widgets and shortcuts, worked out the first time the app is
    // opened (or searched), by group key; and the keys being worked out now.
    private val contents = mutableMapOf<String, WidgetPickerContents>()
    private val loading = mutableSetOf<String>()
    // Keys whose contents came over from the previous list: shown as they
    // were while they are worked out again.
    private val stale = mutableSetOf<String>()
    // Bumped by every submit, so loads for an older list are dropped.
    private var generation = 0
    private val rebuildSoon = Runnable { rebuild() }

    fun submit(list: List<WidgetPickerGroup>, expandAll: Boolean) {
        // A row handed over again as the very same group (the launcher's
        // own, shown first while the rest load) keeps what it has loaded.
        // An app back in a new list (the edit-mode sheet opened again) keeps
        // its rows until they load again, so an open app shows its widgets
        // at once and the list keeps its place.
        val kept = list.mapNotNull { group -> contents[group.key]?.let { group to it } }
        stale.clear()
        kept.forEach { (group, _) -> if (groups.none { it === group }) stale.add(group.key) }
        groups = list
        generation++
        contents.clear()
        loading.clear()
        kept.forEach { (group, loaded) -> contents[group.key] = loaded }
        startExpanded = expandAll
        if (expandAll) list.forEach { expanded.add(it.key) }
        // A tab with nothing in it (a picker for one app's widgets) gives
        // way to one that has something.
        val offered = WidgetPickerTab.offered(list.map { it.widgetCount to it.shortcutCount })
        offered.firstOrNull()?.let { first -> if (tab !in offered) tab = first }
        onTabsOffered(offered)
        rebuild()
    }

    fun filter(text: String) {
        query = text.trim().lowercase()
        // Typing auto-expands matches so results are visible; clearing
        // collapses back to the browse view (unless single-app).
        rebuild()
    }

    // Works a group's contents out in the background; the list redraws
    // when it lands. Results that land together redraw once.
    private fun ensureLoaded(group: WidgetPickerGroup) {
        if ((group.key in contents && group.key !in stale) || !loading.add(group.key)) return
        val ticket = generation
        groupLoader.execute {
            val loaded = runCatching { group.load() }.getOrElse { WidgetPickerContents(emptyList(), emptyList()) }
            mainHandler.post {
                if (ticket != generation) return@post
                loading.remove(group.key)
                stale.remove(group.key)
                contents[group.key] = loaded
                mainHandler.removeCallbacks(rebuildSoon)
                mainHandler.post(rebuildSoon)
            }
        }
    }

    val isEmpty: Boolean get() = groups.isEmpty()

    // Told after each rebuild whether a search has found nothing, once
    // every app it looks in has loaded: the sheet then says so.
    var onNoMatches: (Boolean) -> Unit = {}

    private fun rebuild() {
        val previous = flat.toList()
        flat.clear()
        val q = query
        for (group in groups) {
            if (tab.countIn(group.widgetCount, group.shortcutCount) == 0) continue
            val isExpanded = startExpanded || q.isNotEmpty() || group.key in expanded
            // Searching looks inside every app, so all of them get loaded.
            if (isExpanded) ensureLoaded(group)
            val loaded = contents[group.key]
            val groupMatches = q.isEmpty() || group.label.lowercase().contains(q)
            val widgets = when {
                loaded == null || tab != WidgetPickerTab.WIDGETS -> emptyList()
                groupMatches -> loaded.widgets
                else -> loaded.widgets.filter { it.label.lowercase().contains(q) }
            }
            val shortcuts = when {
                loaded == null || tab != WidgetPickerTab.SHORTCUTS -> emptyList()
                groupMatches -> loaded.shortcuts
                else -> loaded.shortcuts.filter { it.label.lowercase().contains(q) }
            }
            // Not loaded yet: the app's row shows while browsing or when its
            // name matches; a match inside it shows up once it has loaded.
            if (if (loaded == null) !groupMatches else widgets.isEmpty() && shortcuts.isEmpty()) continue
            flat.add(
                WidgetPickerEntry.Header(
                    key = group.key,
                    label = group.label,
                    icon = group.icon,
                    // The count of what this tab lists.
                    widgetCount = if (tab == WidgetPickerTab.WIDGETS) group.widgetCount else 0,
                    shortcutCount = if (tab == WidgetPickerTab.SHORTCUTS) group.shortcutCount else 0,
                    expanded = isExpanded
                )
            )
            if (!isExpanded) continue
            widgets.chunked(2).forEach { pair ->
                flat.add(WidgetPickerEntry.WidgetRow(pair[0], pair.getOrNull(1)))
            }
            flat.addAll(shortcuts)
        }
        // Keep the focused header and unchanged rows in place as groups
        // expand or finish loading. Nebula: a row also draws its slice of the
        // one card, which the rows beside it shape.
        DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = previous.size
            override fun getNewListSize() = flat.size

            override fun areItemsTheSame(old: Int, new: Int): Boolean {
                val a = previous[old]
                val b = flat[new]
                return if (a is WidgetPickerEntry.Header && b is WidgetPickerEntry.Header) a.key == b.key else a == b
            }

            override fun areContentsTheSame(old: Int, new: Int) =
                previous[old] == flat[new] && previous.shapeAt(old) == flat.shapeAt(new)
        }, false).dispatchUpdatesTo(this)
        onNoMatches(q.isNotEmpty() && flat.isEmpty() && loading.isEmpty())
    }

    // Nebula: the list reads as one settings card: each row its slice, a
    // hairline between two closed apps, and an open app tinted with its rows.
    private fun shapeAsCard(view: View, position: Int) {
        val colors = look ?: return
        val shape = flat.shapeAt(position)
        val fill = if (shape.closed) colors.card else colors.tinted
        view.background = colors.row(shape.first, shape.last, fill, shape.lined)
        (view.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            val side = view.resources.getDimensionPixelSize(R.dimen.settings_gutter)
            lp.setMargins(side, 0, side, 0)
            view.layoutParams = lp
        }
    }

    private fun toggle(key: String) {
        if (key in expanded) expanded.remove(key) else expanded.add(key)
        rebuild()
    }

    override fun getItemViewType(position: Int): Int = when (flat[position]) {
        is WidgetPickerEntry.Header -> TYPE_HEADER
        is WidgetPickerEntry.WidgetRow -> TYPE_WIDGET_ROW
        is WidgetPickerEntry.Shortcut -> TYPE_SHORTCUT
        // Never placed in the flat list on its own; rows carry widgets.
        is WidgetPickerEntry.Widget -> TYPE_WIDGET_ROW
    }

    override fun getItemCount(): Int = flat.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(inflationContext ?: parent.context)
        return when (viewType) {
            TYPE_HEADER -> HeaderViewHolder(ItemWidgetPickerHeaderBinding.inflate(inflater, parent, false))
            TYPE_SHORTCUT -> ShortcutViewHolder(ItemWidgetPickerShortcutBinding.inflate(inflater, parent, false))
            else -> RowViewHolder(ItemWidgetPickerRowBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val entry = flat[position]) {
            is WidgetPickerEntry.Header -> (holder as HeaderViewHolder).bind(entry)
            is WidgetPickerEntry.WidgetRow -> (holder as RowViewHolder).bind(entry)
            is WidgetPickerEntry.Shortcut -> (holder as ShortcutViewHolder).bind(entry)
            is WidgetPickerEntry.Widget -> Unit
        }
        shapeAsCard(holder.itemView, position)
    }

    inner class HeaderViewHolder(private val binding: ItemWidgetPickerHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: WidgetPickerEntry.Header) {
            val res = binding.root.context.resources
            binding.headerLabel.text = entry.label
            look?.let {
                binding.headerLabel.setTextColor(it.ink)
                binding.headerCount.setTextColor(it.muted)
            }
            binding.headerIcon.setImageDrawable(entry.icon)
            val parts = buildList {
                if (entry.widgetCount > 0) {
                    add(res.getQuantityString(R.plurals.widget_count, entry.widgetCount, entry.widgetCount))
                }
                if (entry.shortcutCount > 0) {
                    add(res.getQuantityString(R.plurals.shortcut_count, entry.shortcutCount, entry.shortcutCount))
                }
            }
            binding.headerCount.text = parts.joinToString(", ")
            // One focus stop per app, including its count. Nebula: open or
            // closed is the row's state (SpokenRole.folds), said with it.
            binding.root.contentDescription = (listOf(entry.label) + parts).joinToString(", ")
            binding.headerChevron.rotation = if (entry.expanded) 180f else 0f
            SpokenRole.folds(binding.root, entry.expanded)
            binding.root.setOnClickListener { toggle(entry.key) }
        }
    }

    inner class RowViewHolder(private val binding: ItemWidgetPickerRowBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: WidgetPickerEntry.WidgetRow) {
            val slotA = WidgetPickerPreviews.Slot(binding.previewA, binding.liveA)
            bindCell(binding.cellA, slotA, binding.labelA, binding.spanA, entry.first)
            val second = entry.second
            if (second == null) {
                binding.cellB.visibility = View.INVISIBLE
                // A recycled row may still hold another widget's picture,
                // which would keep the empty cell tall and push the lone
                // preview down (the row lines its cells up at the bottom).
                previews.clear(WidgetPickerPreviews.Slot(binding.previewB, binding.liveB))
                binding.cellB.setOnClickListener(null)
            } else {
                binding.cellB.visibility = View.VISIBLE
                val slotB = WidgetPickerPreviews.Slot(binding.previewB, binding.liveB)
                bindCell(binding.cellB, slotB, binding.labelB, binding.spanB, second)
            }
        }

        private fun bindCell(
            cell: View,
            slot: WidgetPickerPreviews.Slot,
            label: TextView,
            span: TextView,
            widget: WidgetPickerEntry.Widget
        ) {
            val preview = slot.preview
            val context = cell.context
            label.text = widget.label
            look?.let {
                label.setTextColor(it.ink)
                span.setTextColor(it.muted)
            }
            span.text = context.getString(R.string.widget_span, widget.spanX, widget.spanY)

            // A preview is boxed by its widget's span and only ever shrunk
            // into that box, so it keeps the size it will take on the grid
            // relative to the others; the cell's own width caps it as well.
            val res = context.resources
            val perCell = res.getDimensionPixelSize(R.dimen.widget_preview_per_cell)
            val floor = res.getDimensionPixelSize(R.dimen.widget_preview_icon)
            preview.maxWidth = maxOf(widget.spanX * perCell, floor)
            preview.maxHeight = (widget.spanY * perCell).coerceIn(
                floor,
                res.getDimensionPixelSize(R.dimen.widget_preview_max_height)
            )

            previews.bind(widget, slot)
            cell.setOnClickListener { onPickWidget(widget.info) }
            // Lifted as whichever preview it shows.
            cell.setOnLongClickListener { onDragWidget?.invoke(widget.info, slot.shown) ?: false }
        }
    }

    inner class ShortcutViewHolder(private val binding: ItemWidgetPickerShortcutBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: WidgetPickerEntry.Shortcut) {
            val context = binding.root.context
            binding.shortcutLabel.text = entry.label
            look?.let {
                binding.shortcutLabel.setTextColor(it.ink)
                binding.shortcutSubtitle.setTextColor(it.muted)
            }
            binding.shortcutIcon.setImageDrawable(entry.icon)
            binding.shortcutSubtitle.text = context.getString(
                when (entry.target) {
                    is ShortcutTarget.Action -> R.string.launcher_action_row_subtitle
                    ShortcutTarget.Activities -> R.string.activities_row_subtitle
                    is ShortcutTarget.Create, is ShortcutTarget.Contact, is ShortcutTarget.Published ->
                        R.string.shortcut_row_subtitle
                }
            )
            binding.root.setOnClickListener { onPickShortcut(entry.target) }
            binding.root.setOnLongClickListener {
                onDragShortcut?.invoke(entry.target, binding.shortcutIcon) ?: false
            }
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_WIDGET_ROW = 1
        private const val TYPE_SHORTCUT = 2

        // One background thread for working out apps' contents, apart from
        // the previews so an opened app never waits behind pictures.
        private val groupLoader: java.util.concurrent.ExecutorService by lazy {
            java.util.concurrent.Executors.newSingleThreadExecutor { task ->
                Thread(task, "widget-picker-apps").apply { isDaemon = true }
            }
        }
        private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    }
}

// Nebula: a row's slice of the list's one card: whether it is at the card's
// top or bottom, a closed app, and under another closed one, where a hairline
// parts the two.
private data class RowShape(val first: Boolean, val last: Boolean, val closed: Boolean, val lined: Boolean)

private fun List<WidgetPickerEntry>.shapeAt(position: Int): RowShape {
    val closed = isClosedApp(position)
    return RowShape(position == 0, position == lastIndex, closed, lined = closed && isClosedApp(position - 1))
}

private fun List<WidgetPickerEntry>.isClosedApp(position: Int): Boolean =
    (getOrNull(position) as? WidgetPickerEntry.Header)?.expanded == false
