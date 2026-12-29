package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.data.ownMargins
import com.jwlei.nebula.ui.FolderWidgetViews
import com.jwlei.nebula.widget.BlurPanelConfig
import com.jwlei.nebula.widget.BlurPanels
import com.jwlei.nebula.widget.ClockStyle
import com.jwlei.nebula.widget.ClockStyles
import com.jwlei.nebula.widget.ClockWidgetProvider
import com.jwlei.nebula.widget.own.OwnWidgets
import com.jwlei.nebula.widget.own.WidgetSettings

// Nebula: all a widget's page can change, as it was before a Reset to default,
// for its Undo. settings: those of one of Nebula's own widgets (a Folder
// widget's too), as stored.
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
