package com.supernova.launcher.ui.settings

import android.appwidget.AppWidgetManager
import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WidgetStacks
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: first on the Widgets page, a row for each widget on the home screen
// that opens its own page, which only the widget's long-press menu (Style) led
// to. The rows are the widgets, so the page is built again as they change
// (SettingsActivity, placed).
internal class YourWidgets(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {

    // One widget: where it stands, and which of its stack it is, from 0.
    data class Placed(
        val itemId: String, val widgetId: Int, val label: String,
        // Its page from 0, null in the dock.
        val page: Int?, val nth: Int, val stacked: Int
    )

    fun rows(): List<SettingItem> {
        val placed = placed(viewModel.state.value.model.items)
        return listOf(SettingItem.Header(R.string.your_widgets)) + placed.map(::row).ifEmpty {
            listOf(noticeRow(context.getString(R.string.your_widgets_none)))
        }
    }

    // Named by the user's own, so it is no search result (Row.titleText).
    private fun row(widget: Placed): SettingItem = SettingItem.Row(
        0,
        subtitle = { where(widget) },
        onClick = { actions.openItem(WidgetTarget(widget.itemId, widget.widgetId).key()) },
        titleText = widget.label.ifBlank { null } ?: named(widget.widgetId) ?: context.getString(R.string.widgets_page)
    )

    private fun where(widget: Placed): String = listOfNotNull(
        widget.page?.let { context.getString(R.string.page_number, it + 1) }
            ?: context.getString(R.string.settings_section_dock),
        context.getString(R.string.stack_position, widget.nth + 1, widget.stacked).takeIf { widget.stacked > 1 }
    ).joinToString(context.getString(R.string.separator))

    // As its app names it.
    private fun named(id: Int): String? =
        AppWidgetManager.getInstance(context).getAppWidgetInfo(id)?.loadLabel(context.packageManager)?.ifBlank { null }

    companion object {
        // The widgets as they stand: page by page, each from its top left,
        // then the dock's. One still to be bound has no page to open.
        fun placed(items: List<LauncherItem>): List<Placed> = items
            .filter { it.container != ContainerType.FOLDER }
            .sortedWith(compareBy({ it.container }, { it.page }, { it.cellY }, { it.cellX }))
            .flatMap { item ->
                val stack = WidgetStacks.of(item)
                stack.mapIndexedNotNull { nth, widget ->
                    widget.appWidgetId?.let { id ->
                        val page = item.page.takeIf { item.container == ContainerType.WORKSPACE }
                        Placed(item.id, id, widget.label, page, nth, stack.size)
                    }
                }
            }
    }
}
