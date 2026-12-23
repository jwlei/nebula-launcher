package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WidgetStacks
import com.supernova.launcher.data.ownMargins
import com.supernova.launcher.ui.FolderWidgetViews
import com.supernova.launcher.widget.BlurPanelConfig
import com.supernova.launcher.widget.BlurPanels
import com.supernova.launcher.widget.ClockStyle
import com.supernova.launcher.widget.ClockStyles
import com.supernova.launcher.widget.ClockWidgetProvider
import com.supernova.launcher.widget.own.OwnWidgets
import com.supernova.launcher.widget.own.WidgetSettings

// Nebula: all a widget's page can change, as it was before a Reset to
// default, for its Undo: the look (none for none), a Clock's style, the
// settings of one of Nebula's own widgets as stored (a Folder widget's
// too), and its item's margins, scale, precision and stack style.
internal class WidgetSnapshot private constructor(
    private val look: BlurPanelConfig?,
    private val clock: ClockStyle?,
    private val settings: String?,
    private val item: LauncherItem?
) {
    fun restore(held: HeldWidget) {
        val context = held.context
        val id = held.id
        if (look != null) BlurPanels.save(context, id, look) else BlurPanels.remove(context, intArrayOf(id))
        clock?.let {
            ClockStyles.save(context, id, it)
            ClockWidgetProvider.update(context, id)
        }
        if (settings != null) {
            WidgetSettings.save(context, id, settings)
        } else {
            WidgetSettings.remove(context, intArrayOf(id))
        }
        OwnWidgets.redrawAll(context)
        FolderWidgetViews.redraw(id)
        item?.let { restore(held, it) }
        held.refresh()
    }

    private fun restore(held: HeldWidget, item: LauncherItem) {
        val viewModel = held.viewModel
        viewModel.setWidgetMargins(item.id, item.ownMargins)
        viewModel.setWidgetScale(item.id, item.widgetScale)
        viewModel.setWidgetPrecision(item.id, item.widgetPrecision)
        if (WidgetStacks.isStack(item)) viewModel.setStackStyle(item.id, WidgetStacks.style(item))
    }

    companion object {
        fun take(held: HeldWidget): WidgetSnapshot = WidgetSnapshot(
            look = if (held.hasLook()) held.look() else null,
            clock = held.clockDefault?.let { ClockStyles.of(held.context, held.id) },
            settings = WidgetSettings.raw(held.context, held.id),
            item = held.item()
        )
    }
}
