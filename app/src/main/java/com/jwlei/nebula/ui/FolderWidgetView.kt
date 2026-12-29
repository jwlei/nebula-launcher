package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.ui.FolderWidgetContent.State
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.widget.FolderCard
import com.jwlei.nebula.widget.FolderCards
import com.jwlei.nebula.widget.FolderWidgetSettings
import com.jwlei.nebula.widget.HostedContent
import com.jwlei.nebula.widget.NebulaWidgetHostView
import java.util.Collections
import java.util.WeakHashMap

// Nebula: a Folder widget: its folder's icons (FolderWidgetTiles), scrolled
// where they don't all fit, with the folder's name over or under them
// (FolderWidgetHeader). Its background, corners, border and padding are
// the widget's look (WidgetLooks), drawn by the view it is in; the icons and
// labels are the folder's own, as on its card (FolderLooks).
//
// A hold on an icon is the icon's (its menu, and its drag: among the others,
// FolderWidgetArrange, or out of the widget). Anywhere else it is the
// widget's: NebulaWidgetHostView times it. taps: null where the widget is
// only shown, on its page in Settings.
@SuppressLint("ViewConstructor")
class FolderWidgetView(
    context: Context,
    private val host: NebulaWidgetHostView,
    private val viewModel: LauncherViewModel,
    icons: ItemIcons,
    private val taps: Taps?
) : LinearLayout(context), HostedContent {

    interface Taps {
        // labeled: whether the tile shows its name.
        fun open(content: FolderWidgetContent, item: LauncherItem, from: View, labeled: Boolean)
        fun hold(widget: FolderWidgetView, content: FolderWidgetContent, item: LauncherItem, from: View)
        fun choose(widgetId: Int)
    }

    // Everything the widget is drawn from: with the same again there is
    // nothing to draw.
    private data class Shown(
        val settings: FolderWidgetSettings,
        val content: FolderWidgetContent,
        val prefs: LauncherPrefs,
        val iconGeneration: Int,
        val paused: Any,
        // False only until the first scan of the apps is in: no word of a
        // folder without apps before that.
        val scanned: Boolean
    )

    private val contents = FolderWidgetContents(context, viewModel)
    private val header = FolderWidgetHeader(context)
    private val tiles = FolderWidgetTiles(context, viewModel, icons)
    private val hint = FolderWidgetHint(context, tiles)
    private val notice = TextView(context).apply {
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.text_secondary))
    }
    private var shown: Shown? = null
    private val arrange = FolderWidgetArrange(
        host, tiles,
        keep = { taps?.let { FolderWidgetPicker(context, viewModel, widgetId).arranger() } },
        redraw = ::refresh
    )

    val widgetId: Int get() = host.appWidgetId
    override val view: View get() = this
    override val holdsPress: Boolean get() = tiles.holdsPress
    override var sideways: Boolean by tiles::sideways

    init {
        orientation = VERTICAL
        val body = FrameLayout(context)
        body.addView(tiles, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        body.addView(notice, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        body.addView(hint, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(body, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        if (taps != null) notice.setOnClickListener { taps.choose(widgetId) }
        FolderWidgetViews.add(this)
        refresh()
    }

    // The drag among the others of the icon just held.
    fun arrangeDrag(layer: DragLayer): LiveDragController.WindowDrag? =
        arrange.drag(layer) { viewModel.state.value.prefs }

    // Its settings, its folder or the launcher's may have changed. With an
    // icon in the hand it waits until that is let go of.
    fun refresh() {
        if (arrange.busy) return
        val settings = FolderWidgetSettings.store.of(context, widgetId)
        val content = contents.of(settings)
        val state = viewModel.state.value
        val folder = FolderLooks.prefs(state.prefs, content.look)
        val prefs = folder.withFolders { copy(folderLabels = settings.showsLabels(folder.folders.folderLabels)) }
        val next = Shown(settings, content, prefs, state.iconGeneration, state.pausedApps, state.apps.isNotEmpty())
        if (next == shown) return
        shown = next
        dress(next)
        show(next)
    }

    // The badges on its icons moved, or some icons changed.
    fun refreshIcons(shows: (LauncherItem) -> Boolean) = tiles.refreshIcons(shows)

    // The wallpaper's colours moved, which nothing it is drawn from says.
    fun recolour() {
        shown?.let(::dress)
    }

    override fun wear(text: Int) {
        header.wear(text)
        notice.setTextColor(text)
        tiles.wear(text)
        hint.wear(text)
    }

    override fun turns(dx: Float): Boolean = tiles.scroll.turns(dx)

    // Its folder's card, for its look (WidgetLooks). A folder with a style
    // of its own is resolved with that; the launcher's is put back after it,
    // as the last one resolved is the one drawables read (SurfaceGradients).
    private fun dress(next: Shown) {
        val look = next.content.look
        FolderCards.keep(widgetId, FolderCard.of(context, next.prefs, look))
        if (look?.style != null) Styles.resolve(context, viewModel.state.value.prefs)
    }

    private fun show(next: Shown) {
        val content = next.content
        val said = noticeOf(next)
        notice.isVisible = said != null
        said?.let(notice::setText)
        tiles.isVisible = said == null
        hint.isVisible = said == null && next.settings.scrollHint
        val count = content.items.size.takeIf { next.prefs.folders.folderShowCount }
        header.isVisible = next.settings.header && content.state == State.SHOWN &&
            (content.title.isNotBlank() || count != null)
        header.show(content.title, count, next.settings.headerAt)
        placeHeader(next.settings.headerAt.top)
        val acts = FolderWidgetTiles.Acts(
            tap = { item, from -> taps?.open(content, item, from, next.prefs.folders.folderLabels) },
            hold = taps?.let { { item, from -> it.hold(this, content, item, from) } }
        )
        tiles.show(content, next.prefs, next.settings, acts)
    }

    private fun noticeOf(next: Shown): Int? = when {
        next.content.state == State.UNSET -> R.string.widget_folder_unset
        next.content.state == State.GONE -> R.string.widget_folder_gone
        next.content.items.isEmpty() && next.scanned -> R.string.widget_folder_empty
        else -> null
    }

    private fun placeHeader(top: Boolean) {
        val at = if (top) 0 else childCount - 1
        if (indexOfChild(header) == at) return
        removeView(header)
        addView(header, if (top) 0 else childCount)
    }

    companion object {
        // The widget as its page in Settings shows it: no taps.
        fun still(context: Context, viewModel: LauncherViewModel): (NebulaWidgetHostView) -> HostedContent {
            val icons = ItemIcons(context, viewModel)
            return { host -> FolderWidgetView(context, host, viewModel, icons, taps = null) }
        }
    }
}

// Nebula: every Folder widget's view there is, on the home screen and on its
// page in Settings, for whatever changes what they show. Weak: a view let go
// of drops out by itself.
object FolderWidgetViews {

    private val views: MutableSet<FolderWidgetView> = Collections.newSetFromMap(WeakHashMap())

    internal fun add(view: FolderWidgetView) {
        views += view
    }

    // One widget's, or all of them; one with nothing new to show stays as it is.
    fun redraw(id: Int? = null) =
        views.toList().filter { id == null || it.widgetId == id }.forEach(FolderWidgetView::refresh)

    fun refreshIcons(shows: (LauncherItem) -> Boolean) = views.toList().forEach { it.refreshIcons(shows) }

    fun recolour() = views.toList().forEach(FolderWidgetView::recolour)
}
