package com.supernova.launcher.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.DockSpans
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.widget.BlurPanels
import com.supernova.launcher.widget.ListLauncherProvider
import com.supernova.launcher.widget.WidgetStackProvider

// Nebula: a widget dropped on the home screen's dock, one already placed or
// one from the picker. Where it goes and what moves aside is DockSpans';
// this asks it against the layout as it is now, so the drag knows at the
// lift whether the drop is taken and where its picture flies to.
class DockWidgetDrops(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    // Binds a picker widget for the dock (WidgetController.bind).
    private val bind: (AppWidgetProviderInfo, WidgetController.Target) -> Unit
) {

    // Whether the dock takes what is dragged: any icon, folder or shortcut,
    // and a widget that is one widget (DockSpans.canDock). The picker's
    // Widget stack, List launcher and Blur panel are a page's.
    fun takes(payload: DragPayload): Boolean = when (payload) {
        is DragPayload.NewShortcut -> false
        is DragPayload.NewWidget -> takes(payload.info)
        is DragPayload.ExistingItem ->
            itemOf(payload)?.let { it.itemType != ItemType.WIDGET || DockSpans.canDock(it) } != false
        else -> true
    }

    private fun takes(info: AppWidgetProviderInfo): Boolean =
        !WidgetStackProvider.isStack(context, info) && !ListLauncherProvider.isList(context, info) &&
            !BlurPanels.isPanel(info)

    // The dock cells the widget would be on after a drop on `hit`; empty for
    // anything but a widget, and where the drop would be refused.
    fun cells(payload: DragPayload, hit: Int): List<Int> {
        val state = viewModel.state.value
        return probe(payload, hit)?.takeIf { it.after !== state.model }
            ?.let { DockSpans.cellsOf(it.after, it.id, DockSpans.Grid.of(state.prefs)) }.orEmpty()
    }

    // Makes the drop. Null for anything but a widget, which the dock's own
    // drop rules place; false when the dock has no room, with a word why.
    fun drop(payload: DragPayload, hit: Int): Boolean? {
        val probe = probe(payload, hit) ?: return null
        val taken = probe.after !== viewModel.state.value.model
        when {
            !taken -> {
                val docks = payload !is DragPayload.ExistingItem || itemOf(payload)?.let(DockSpans::canDock) == true
                val why = if (docks) R.string.no_room_in_dock else R.string.widget_not_in_dock
                Toast.makeText(context, why, Toast.LENGTH_SHORT).show()
            }
            payload is DragPayload.ExistingItem -> viewModel.moveWidgetToDock(payload.itemId, hit)
            payload is DragPayload.NewWidget ->
                bind(payload.info, WidgetController.Target.Dock(hit, payload.spanX, payload.spanY))
        }
        return taken
    }

    // The layout after the drop (the same one when it is refused), and the
    // widget's id in it.
    private class Probe(val after: LauncherModel, val id: String)

    private fun probe(payload: DragPayload, hit: Int): Probe? {
        val state = viewModel.state.value
        val grid = DockSpans.Grid.of(state.prefs)
        return when (payload) {
            is DragPayload.ExistingItem -> itemOf(payload)?.takeIf { it.itemType == ItemType.WIDGET }?.let { item ->
                val page = state.prefs.gridCols to state.prefs.gridRows
                Probe(DockSpans.docked(state.model, item.id, hit, grid, page), item.id)
            }
            is DragPayload.NewWidget -> takes(payload.info).takeIf { it }?.let {
                val new = LauncherItem(
                    id = NEW, itemType = ItemType.WIDGET, container = ContainerType.DOCK,
                    spanX = payload.spanX, spanY = payload.spanY
                )
                Probe(DockSpans.added(state.model, new, hit, grid), NEW)
            }
            else -> null
        }
    }

    private fun itemOf(payload: DragPayload.ExistingItem): LauncherItem? =
        viewModel.state.value.model.items.firstOrNull { it.id == payload.itemId }

    private companion object {
        // A widget still to be bound, while the drop is only asked about.
        const val NEW = "new dock widget"
    }
}
