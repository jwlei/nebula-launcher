package com.jwlei.nebula.data

import com.jwlei.nebula.modes.FavoriteWidget
import com.jwlei.nebula.modes.FavoriteWidgets
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherModes

// Nebula: one widget waiting for an id, by where it is. place: as its look
// waits for it (WidgetPlace).
internal sealed interface WaitingWidget {
    val place: String

    data class OnPage(val itemId: String, val index: Int) : WaitingWidget {
        override val place get() = WidgetPlace.item(itemId, index)
    }

    data class OnCard(val cardId: String) : WaitingWidget {
        override val place get() = WidgetPlace.card(cardId)
    }

    // By the id below zero it has while it waits.
    data class InFavorites(val waitingId: Int) : WaitingWidget {
        override val place get() = WidgetPlace.favorite(waitingId)
    }

    data class OnDrawerDock(val deadId: Int) : WaitingWidget {
        override val place get() = WidgetPlace.dock(deadId)
    }
}

// Nebula: a waiting widget given the id it was bound under, once. A restore
// that changes the accent or the dark mode makes the home screen again while
// its first binds are still being written, and the new one, which sees the
// widgets still waiting, binds them all a second time. The first id written
// stays, with the look that waited (KeptLooks.adopt); null says there is
// nothing waiting there for this provider any more, and the id is given back.
internal object WaitingWidgets {

    fun layout(model: LauncherModel, waiting: WaitingWidget, provider: String, id: Int): LauncherModel? =
        when (waiting) {
            is WaitingWidget.OnPage -> LauncherModes.onEvery(model) { shown ->
                WidgetStacks.edited(shown, waiting.itemId) { widgets ->
                    widgets.mapIndexed { at, widget ->
                        val waits = at == waiting.index && widget.appWidgetId == null && widget.provider == provider
                        if (waits) widget.copy(appWidgetId = id) else widget
                    }
                }
            }
            is WaitingWidget.OnCard -> model.copy(
                feedCards = model.feedCards.map { card ->
                    val waits = card.id == waiting.cardId && card.appWidgetId == null &&
                        card.widgetProvider == provider
                    if (waits) card.copy(appWidgetId = id, featuredTarget = id.toString()) else card
                }
            )
            else -> model
        }.takeIf { it != model }

    fun settings(prefs: LauncherPrefs, waiting: WaitingWidget, provider: String, id: Int): LauncherPrefs? =
        when (waiting) {
            is WaitingWidget.InFavorites -> prefs.takeIf {
                FavoriteWidgets.of(it).any { widget -> widget.waits(waiting, provider) }
            }?.let {
                HomeScreens.withList(it) {
                    copy(favorites = FavoriteWidgets.boundAgain(favorites.orEmpty(), waiting.waitingId, id))
                }
            }
            is WaitingWidget.OnDrawerDock -> prefs.takeIf {
                DrawerExtras.of(it).dock.providers[DrawerDock.widgetKey(waiting.deadId)] == provider
            }?.let {
                DrawerExtras.with(it) { copy(dock = DockWidgetRestore.boundAgain(dock, waiting.deadId, id)) }
            }
            else -> null
        }

    private fun FavoriteWidget.waits(waiting: WaitingWidget.InFavorites, provider: String) =
        id == waiting.waitingId && this.provider == provider
}
