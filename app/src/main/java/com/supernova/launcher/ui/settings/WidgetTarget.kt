package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.StackedWidget
import com.supernova.launcher.data.WidgetStacks
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the one widget a widget's page is for: the home screen item it is
// on (its margins, scale, precision, a stack's style) and its widget id (its
// look, a Clock's style, the settings of Nebula's own widgets, all kept by
// id). In a stack, the widget that showed when its Style was tapped.
internal class WidgetTarget(val itemId: String, val widgetId: Int) {

    fun item(viewModel: LauncherViewModel): LauncherItem? =
        viewModel.state.value.model.items.firstOrNull { it.id == itemId }

    // The widget itself in its item: its provider and name; null once gone.
    fun widget(viewModel: LauncherViewModel): StackedWidget? =
        item(viewModel)?.let(WidgetStacks::of)?.firstOrNull { it.appWidgetId == widgetId }

    fun key(): String = "$PREFIX$widgetId:$itemId"

    companion object {
        private const val PREFIX = "widget:"

        fun fromKey(key: String?): WidgetTarget? {
            val rest = key?.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)
            val id = rest?.substringBefore(':')?.toIntOrNull()
            val itemId = rest?.substringAfter(':', "")
            return if (id != null && !itemId.isNullOrEmpty()) WidgetTarget(itemId, id) else null
        }
    }
}
