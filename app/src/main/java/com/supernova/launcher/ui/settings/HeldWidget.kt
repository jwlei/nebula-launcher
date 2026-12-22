package com.supernova.launcher.ui.settings

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetScale
import com.supernova.launcher.data.ownMargins
import com.supernova.launcher.ui.FolderWidgetView
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.preview.ShownWidget
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import com.supernova.launcher.ui.theme.WidgetRoom
import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.BlurPanels
import com.supernova.launcher.widget.ClockStyle
import com.supernova.launcher.widget.ClockWidgetProvider
import com.supernova.launcher.widget.FolderCards
import com.supernova.launcher.widget.FolderWidgetProvider
import com.supernova.launcher.widget.WidgetLooks

// Nebula: the one widget a widget's page edits, as its rows read and write
// it. Its look is kept by widget id outside the prefs (BlurPanels), so the
// rows read it when they are bound, and a write redraws the widget on the
// home screen (BlurPanels.redraw) and asks the page to show it again
// (refresh). What the item holds (its margins, scale, precision, a stack's
// style) goes through the view model, and the page follows its model.
internal class HeldWidget(private val host: ItemPage.Host, val target: WidgetTarget) {

    val context: Context get() = host.context
    val viewModel: LauncherViewModel get() = host.viewModel
    val id: Int get() = target.widgetId

    // What it is, read once as the page opens: from the system, which knows
    // at once, where the layout may still be on its way to a fresh Settings.
    private val info: AppWidgetProviderInfo? =
        AppWidgetManager.getInstance(host.context).getAppWidgetInfo(target.widgetId)
    val provider: String? = info?.provider?.flattenToString() ?: target.widget(host.viewModel)?.provider
    val panel: Boolean = BlurPanels.isPanel(provider)

    // An open folder, whose look is its folder's card's until it is changed.
    val folder: Boolean = FolderWidgetProvider.isFolder(provider)

    // A Clock or the Clock line: the style its Reset goes back to.
    val clockDefault: ClockStyle? = ClockWidgetProvider.defaultStyle(host.context, provider)

    fun prefs(): LauncherPrefs = viewModel.state.value.prefs

    // Its name: as placed, else as its app gives it.
    fun name(): String? = target.widget(viewModel)?.label?.ifBlank { null }
        ?: info?.loadLabel(context.packageManager)?.ifBlank { null }

    fun item(): LauncherItem? = target.item(viewModel)

    fun hasLook(): Boolean = panel || BlurPanels.has(context, id)

    // Its look as stored; one with none yet is a plain one, nothing behind
    // it and every widget's corners (a Folder widget's: its folder's card),
    // which the first change stores.
    fun look(): BlurPanelConfig =
        WidgetLooks.lookOf(context, id, provider) ?: BlurPanelConfig.plain(prefs().widgetCornerRadius)

    // As drawn: with the colours it takes from elsewhere (LookSource), and
    // the rest of a folder card's look.
    fun worn(): BlurPanelConfig = WidgetLooks.worn(context, id, look())

    // A look shown by live and not yet written: the next write stores it,
    // even one that changes nothing more.
    var unsaved = false
        private set
    private var showing = false

    // change's writes are only shown, on the home screen and in the
    // previews (BlurPanels.redraw): a bar is being dragged, a colour picked.
    // The write that follows it, as the drag ends, stores the look.
    fun live(change: () -> Unit) {
        showing = true
        try {
            change()
        } finally {
            showing = false
        }
    }

    fun write(next: BlurPanelConfig) {
        val same = hasLook() && next == look()
        when {
            showing -> if (!same) {
                BlurPanels.save(context, id, next, persist = false)
                unsaved = true
            }
            !same || unsaved -> {
                unsaved = false
                BlurPanels.save(context, id, next)
                refresh()
            }
        }
    }

    fun edit(change: (BlurPanelConfig) -> BlurPanelConfig) = write(change(look()))

    fun refresh() = host.refresh()

    // Why a layout row can't change it now: the home screen is locked, as
    // its menu keeps its margin and scale then.
    val locked: (LauncherPrefs) -> Int? = { if (it.desktopLocked) R.string.desktop_locked_toast else null }
}

// Nebula: the border its look follows, for WidgetBorder.
internal fun HeldWidget.followedOutline(): SurfaceBorder.Outline = WidgetLooks.followedOutline(id, look())

// Nebula: the padding a side it doesn't set has: the Widgets surface's, or a
// Folder widget's card's.
internal fun HeldWidget.basePadding(prefs: LauncherPrefs): WidgetRoom =
    FolderCards.of(id)?.takeIf { folder }?.padding ?: WidgetRoom.padding(prefs)

// Nebula: the prefs a preview of the widget draws with (its page's, its
// colour sheet's): its margins, corners and steps.
internal fun HeldWidget.shown(prefs: LauncherPrefs): LauncherPrefs {
    val item = item()
    val room = WidgetRoom.margin(prefs, item?.ownMargins)
    return SurfaceSpacing.with(prefs, SurfaceId.WIDGETS) {
        it.copy(marginTop = room.top, marginBottom = room.bottom, marginSide = room.side)
    }.copy(
        widgetCornerRadius = worn().cornerDp,
        widgetPrecision = item?.widgetPrecision ?: prefs.widgetPrecision
    )
}

// Nebula: the widget itself in a preview, in place of the sample
// (WidgetPagePreview).
internal fun HeldWidget.shownWidget(): ShownWidget = ShownWidget(
    id,
    { WidgetRoom.margin(prefs(), item()?.ownMargins) },
    { (item()?.let(WidgetScale::percent) ?: WidgetScale.NONE) / WidgetScale.NONE.toFloat() },
    folder = FolderWidgetView.still(context, viewModel)
)
