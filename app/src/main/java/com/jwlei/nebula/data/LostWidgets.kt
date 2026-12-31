package com.jwlei.nebula.data

import com.jwlei.nebula.modes.FavoriteWidgets
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherModes

// Nebula: its own widgets whose ids Android dropped, as an update renamed the
// classes they are kept by (widget/RenamedWidgets, which gives them new ones).
// What is lost, and the layout and settings with what came back. Every place
// WidgetIdSources lists has its part here.
internal object LostWidgets {

    // By their dead ids, each lost widget's provider. dockProvider: the
    // drawer's dock keeps an id alone, so another place has to say whose it is.
    fun find(
        model: LauncherModel,
        prefs: LauncherPrefs,
        dockProvider: (Int) -> String?,
        isLost: (appWidgetId: Int, provider: String) -> Boolean
    ): Map<Int, String> {
        val placed = LauncherModes.itemsOf(model).flatMap(WidgetStacks::of).map { it.appWidgetId to it.provider } +
            model.feedCards.map { it.appWidgetId to it.widgetProvider } +
            FavoriteWidgets.of(prefs).map { it.id to it.provider } +
            (prefs.search.searchBarWidgetId to prefs.search.searchBarWidgetProvider) +
            DrawerExtras.of(prefs).dock.widgetIds().map { it to dockProvider(it) }
        return placed.mapNotNull { (id, provider) -> provider?.let { (id ?: 0) to it } }
            .filter { (id, provider) -> id > 0 && isLost(id, provider) }
            .toMap()
    }

    // back: old id to new, for those bound again. The others lose theirs and
    // wait as a restored backup's do, each on its placeholder.
    fun layout(model: LauncherModel, lost: Set<Int>, back: Map<Int, Int>): LauncherModel {
        fun now(id: Int?): Int? = if (id in lost) back[id] else id
        return LauncherModes.onEvery(model) { shown ->
            shown.copy(
                items = shown.items.map { item ->
                    WidgetStacks.with(item, WidgetStacks.of(item).map { it.copy(appWidgetId = now(it.appWidgetId)) })
                }
            )
        }.copy(
            feedCards = model.feedCards.map { card ->
                val id = now(card.appWidgetId)
                if (id == card.appWidgetId) card else card.copy(appWidgetId = id, featuredTarget = id?.toString())
            }
        )
    }

    // A favorite waits as an item does. The drawer dock's has no placeholder:
    // it keeps its cell and its dead id, and its provider beside it now, to be
    // bound by. The search bar's goes, and the built-in bar is back.
    fun settings(prefs: LauncherPrefs, lost: Map<Int, String>, back: Map<Int, Int>): LauncherPrefs {
        val waiting = lost.filterKeys { it !in back }
        val remapped = FavoriteWidgets.remapped(prefs, back) { _, _ -> true }
        val favorites = FavoriteWidgets.withStaleCleared(remapped) { id, _ -> id !in waiting }
        val bar = prefs.search.searchBarWidgetId
        val withBar = when (bar) {
            in back -> favorites.withSearch { copy(searchBarWidgetId = back.getValue(bar)) }
            in waiting -> favorites.withSearch { copy(searchBarWidgetId = 0, searchBarWidgetProvider = "") }
            else -> favorites
        }
        val dock = DrawerExtras.of(prefs).dock
        if (dock.widgetIds().none { it in lost }) return withBar
        return DrawerExtras.with(withBar) {
            copy(dock = dockNamed(DockWidgetRestore.applied(dock) { id, _ -> back[id] ?: id }, waiting))
        }
    }

    private fun dockNamed(dock: DrawerDock, waiting: Map<Int, String>): DrawerDock = dock.copy(
        providers = dock.providers +
            waiting.filterKeys { it in dock.widgetIds() }.mapKeys { (id, _) -> DrawerDock.widgetKey(id) }
    )

    // By its dead id, the place each one still waiting has once layout() and
    // settings() are done, as WidgetPlace names it.
    fun places(model: LauncherModel, prefs: LauncherPrefs, waiting: Set<Int>): Map<Int, String> = buildMap {
        LauncherModes.itemsOf(model).forEach { item ->
            WidgetStacks.of(item).forEachIndexed { index, widget ->
                widget.appWidgetId?.let { put(it, WidgetPlace.item(item.id, index)) }
            }
        }
        model.feedCards.forEach { card -> card.appWidgetId?.let { put(it, WidgetPlace.card(card.id)) } }
        val after = FavoriteWidgets.withStaleCleared(prefs) { id, _ -> id !in waiting }
        FavoriteWidgets.of(prefs).zip(FavoriteWidgets.of(after)).forEach { (was, now) ->
            put(was.id, WidgetPlace.favorite(now.id))
        }
        DrawerExtras.of(prefs).dock.widgetIds().forEach { put(it, WidgetPlace.dock(it)) }
    }.filterKeys { it in waiting }
}

// Nebula: where a widget with no live id waits to be bound again, as text: its
// look and its pictures are kept by it until then (widget/KeptLooks).
internal object WidgetPlace {
    fun item(itemId: String, index: Int): String = "$itemId#$index"
    fun card(cardId: String): String = item(cardId, 0)

    // By the id below zero it has while it waits (FavoriteWidget.id).
    fun favorite(waitingId: Int): String = item("favorite", waitingId)

    // The drawer dock's, by its dead id.
    fun dock(deadId: Int): String = item("drawer-dock", deadId)

    // A widget and the id it has, null while it waits.
    data class Placed(val place: String, val id: Int?)

    fun ofItems(items: List<LauncherItem>): List<Placed> = items.flatMap { item ->
        WidgetStacks.of(item).mapIndexed { index, widget -> Placed(item(item.id, index), widget.appWidgetId) }
    }

    // Every place a backup brings a widget back to: not the drawer dock, which
    // loses one that is not bound here, nor the search bar. A favorite's is the
    // one it waits in once its id is cleared (FavoriteWidgets.withStaleCleared).
    fun all(model: LauncherModel, prefs: LauncherPrefs): List<Placed> =
        ofItems(LauncherModes.itemsOf(model)) +
            model.feedCards.filter { it.widgetProvider != null }.map { Placed(card(it.id), it.appWidgetId) } +
            HomeScreens.list(prefs).favorites.orEmpty().mapIndexedNotNull { index, favorite ->
                favorite.widget?.let {
                    if (it.id > 0) Placed(favorite(-index - 1), it.id) else Placed(favorite(it.id), null)
                }
            }
}
