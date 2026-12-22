package com.supernova.launcher.data

import com.supernova.launcher.modes.LauncherModes

// A backup's widget ids mean something only on the install that wrote it, and
// then only while they are still bound: any other is cleared, so it can't show
// someone else's widget. The provider stays, for WidgetController to bind a
// new id to.
internal object RestoredWidgets {

    // What the import's message counts: widgets and widget cards with no id.
    fun needingRebind(model: LauncherModel): Int =
        LauncherModes.itemsOf(model).sumOf { item -> WidgetStacks.of(item).count { it.appWidgetId == null } } +
            model.feedCards.count { it.widgetProvider != null && it.appWidgetId == null }

    // Android's own restore (WidgetHostRestore) re-bound every widget under a
    // new id and had its app move the settings across, so a layout saved with
    // the dead ids only has to follow the map: those widgets then come up as
    // they were, with no setup to repeat. A new id is taken only while it is
    // really bound to the provider the item was saved with - a map from some
    // other restore must never park a stranger's widget in a cell.
    fun withRemappedIds(
        model: LauncherModel,
        oldToNew: Map<Int, Int>,
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean
    ): LauncherModel {
        if (oldToNew.isEmpty()) return model
        fun remap(id: Int?, provider: String?): Int? {
            val moved = id?.let(oldToNew::get) ?: return id
            return if (widgetBound(moved, provider)) moved else id
        }
        return model.copy(
            items = model.items.map { item ->
                WidgetStacks.with(
                    item, WidgetStacks.of(item).map { it.copy(appWidgetId = remap(it.appWidgetId, it.provider)) }
                )
            },
            feedCards = model.feedCards.map { card ->
                card.copy(appWidgetId = remap(card.appWidgetId, card.widgetProvider))
            }
        )
    }

    // Nebula: whether a new id from that map can be taken over. `held`: the
    // ids Android's host has for the launcher. One of them with no provider to
    // show yet is a widget whose app is still being installed on the new
    // phone: Android keeps it, settings and all, until the app comes. It is
    // taken over at once, since an id left out of the layout is swept away.
    fun takenOver(
        held: Set<Int>,
        providerOf: (appWidgetId: Int) -> String?
    ): (appWidgetId: Int, provider: String?) -> Boolean = { id, provider ->
        id in held && provider != null && (providerOf(id) ?: provider) == provider
    }

    fun withStaleCleared(
        model: LauncherModel,
        widgetBound: (appWidgetId: Int, provider: String?) -> Boolean
    ): LauncherModel = model.copy(
        items = model.items.map { item ->
            val widgets = WidgetStacks.of(item).map {
                val id = it.appWidgetId
                if (id != null && !widgetBound(id, it.provider)) it.copy(appWidgetId = null) else it
            }
            WidgetStacks.with(item, widgets)
        },
        feedCards = model.feedCards.map { card ->
            val id = card.appWidgetId
            if (id != null && !widgetBound(id, card.widgetProvider)) card.copy(appWidgetId = null) else card
        }
    )
}
