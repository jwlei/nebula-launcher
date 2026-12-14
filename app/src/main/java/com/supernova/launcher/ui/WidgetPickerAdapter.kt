package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ItemWidgetPickerHeaderBinding
import com.supernova.launcher.databinding.ItemWidgetPickerRowBinding
import com.supernova.launcher.databinding.ItemWidgetPickerShortcutBinding

// Add list: collapsible per-app cards, each expanding into a
// two-column grid of widget previews followed by the app's shortcut rows.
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

    // Nebula: the tray's app (WidgetAppTray), listed alone and open; null for
    // all. onApps: the apps, or which of them it is, changed.
    var only: String? = null
        set(value) {
            field = value
            rebuild()
            onApps()
        }
    var onApps: () -> Unit = {}
    val apps: List<WidgetPickerGroup> get() = groups

    private var groups: List<WidgetPickerGroup> = emptyList()
    private var query: String = ""
    // Packages currently expanded. A single-app picker (the popup "Widgets"
    // row) starts fully expanded; the general picker starts collapsed.
    private val expanded = mutableSetOf<String>()
    private var startExpanded = false

    private val flat = mutableListOf<WidgetPickerEntry>()
    private val previewCache = LruCache<String, Drawable>(40)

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
        only = only?.takeIf { key -> list.any { it.key == key } }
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
        flat.clear()
        val q = query
        for (group in if (q.isEmpty() && only != null) groups.filter { it.key == only } else groups) {
            val isExpanded = startExpanded || q.isNotEmpty() || group.key in expanded || group.key == only
            // Searching looks inside every app, so all of them get loaded.
            if (isExpanded) ensureLoaded(group)
            val loaded = contents[group.key]
            val groupMatches = q.isEmpty() || group.label.lowercase().contains(q)
            val widgets = when {
                loaded == null -> emptyList()
                groupMatches -> loaded.widgets
                else -> loaded.widgets.filter { it.label.lowercase().contains(q) }
            }
            val shortcuts = when {
                loaded == null -> emptyList()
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
                    widgetCount = group.widgetCount,
                    shortcutCount = group.shortcutCount,
                    expanded = isExpanded
                )
            )
            if (!isExpanded) continue
            widgets.chunked(2).forEach { pair ->
                flat.add(WidgetPickerEntry.WidgetRow(pair[0], pair.getOrNull(1)))
            }
            flat.addAll(shortcuts)
        }
        notifyDataSetChanged()
        onNoMatches(q.isNotEmpty() && flat.isEmpty() && loading.isEmpty())
    }

    // Nebula: the list reads as one settings card: each row its slice, a
    // hairline between two closed apps, and an open app tinted with its rows.
    private fun shapeAsCard(view: View, position: Int) {
        val colors = look ?: return
        val entry = flat[position]
        val over = flat.getOrNull(position - 1)
        val closed = entry is WidgetPickerEntry.Header && !entry.expanded
        val lined = closed && over is WidgetPickerEntry.Header && !over.expanded
        val fill = if (closed) colors.card else colors.tinted
        view.background = colors.row(position == 0, position == flat.lastIndex, fill, lined)
        (view.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            val side = view.resources.getDimensionPixelSize(R.dimen.settings_gutter)
            lp.setMargins(side, 0, side, 0)
            view.layoutParams = lp
        }
    }

    private fun toggle(key: String) {
        if (key == only) {
            expanded.remove(key)
            only = null
            return
        }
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
            binding.headerChevron.rotation = if (entry.expanded) 180f else 0f
            binding.root.setOnClickListener { toggle(entry.key) }
        }
    }

    inner class RowViewHolder(private val binding: ItemWidgetPickerRowBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: WidgetPickerEntry.WidgetRow) {
            bindCell(binding.cellA, binding.previewA, binding.labelA, binding.spanA, entry.first)
            val second = entry.second
            if (second == null) {
                binding.cellB.visibility = View.INVISIBLE
                // A recycled row may still hold another widget's picture,
                // which would keep the empty cell tall and push the lone
                // preview down (the row lines its cells up at the bottom).
                binding.previewB.tag = null
                binding.previewB.setImageDrawable(null)
                binding.cellB.setOnClickListener(null)
            } else {
                binding.cellB.visibility = View.VISIBLE
                bindCell(binding.cellB, binding.previewB, binding.labelB, binding.spanB, second)
            }
        }

        private fun bindCell(
            cell: View,
            preview: ImageView,
            label: TextView,
            span: TextView,
            widget: WidgetPickerEntry.Widget
        ) {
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

            val cacheKey = widget.info.provider.flattenToString()
            preview.tag = cacheKey
            val cached = previewCache.get(cacheKey)
            if (cached != null) {
                preview.setImageDrawable(cached)
            } else {
                // Loading opens the provider app's resources and decodes a
                // bitmap, which on the main thread made the picker stutter as
                // a group opened or a search matched many widgets.
                preview.setImageDrawable(null)
                val appContext = context.applicationContext
                previewLoader.execute {
                    // Providers that only declare a previewLayout hand back
                    // nothing usable here; fall back to the app icon, as the
                    // launcher draws it. The cell shows a preview at its own
                    // size, so the stand-in icon is drawn at a fixed one.
                    val loaded = runCatching { widget.info.loadPreviewImage(appContext, 0) }.getOrNull()
                        ?.takeIf { it.intrinsicWidth > 0 && it.intrinsicHeight > 0 }
                        ?: (
                            widget.appIcon
                                ?: runCatching {
                                    appContext.packageManager.getApplicationIcon(widget.info.provider.packageName)
                                }.getOrNull()
                                ?: AppCompatResources.getDrawable(appContext, R.drawable.ic_widget)
                            )?.let { icon ->
                            val size = appContext.resources.getDimensionPixelSize(R.dimen.widget_preview_icon)
                            runCatching {
                                // With room for an app icon's shadow, which
                                // a copy at its own size cut off.
                                val inner = (size / (1f + 2 * ICON_PICTURE_ROOM_FRACTION)).toInt()
                                iconPictureWithRoom(icon, inner, inner).first.toDrawable(appContext.resources)
                            }.getOrNull()
                        }
                    mainHandler.post {
                        if (loaded != null) previewCache.put(cacheKey, loaded)
                        // The cell may show another widget by now.
                        if (preview.tag == cacheKey) preview.setImageDrawable(loaded)
                    }
                }
            }
            cell.setOnClickListener { onPickWidget(widget.info) }
            cell.setOnLongClickListener { onDragWidget?.invoke(widget.info, preview) ?: false }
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
                    is ShortcutTarget.Create -> R.string.shortcut_row_subtitle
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

        // One background thread for every picker's previews, in the order
        // the cells asked for them.
        private val previewLoader: java.util.concurrent.ExecutorService by lazy {
            java.util.concurrent.Executors.newSingleThreadExecutor { task ->
                Thread(task, "widget-previews").apply { isDaemon = true }
            }
        }
        private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    }
}
