package com.jwlei.nebula.modes

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.widget.WidgetSizing
import kotlinx.serialization.Serializable

// A widget among the A-Z list's favorites. id: its host id, or below zero
// while it has none (a restored backup), when it is added again by a tap.
// cols only counts in a grid: in a list it takes the whole width.
@Serializable
data class FavoriteWidget(
    val id: Int,
    val provider: String,
    val label: String = "",
    val cols: Int = 2,
    val rows: Int = 2
)

// The favorites' widgets live in a pref, not the layout, so everything that
// keeps track of widget ids asks here too.
object FavoriteWidgets {

    const val MAX_ROWS = 8

    fun of(prefs: LauncherPrefs): List<FavoriteWidget> =
        HomeScreens.list(prefs).favorites.orEmpty().mapNotNull { it.widget }

    // The live ones: the rest the orphan sweep may take.
    fun ids(prefs: LauncherPrefs): List<Int> = of(prefs).map { it.id }.filter { it > 0 }

    // After Android's own restore: the ids it re-bound.
    fun remapped(
        prefs: LauncherPrefs, oldToNew: Map<Int, Int>, bound: (Int, String?) -> Boolean
    ): LauncherPrefs = edited(prefs) { _, widget ->
        oldToNew[widget.id]?.takeIf { bound(it, widget.provider) }?.let { widget.copy(id = it) } ?: widget
    }

    // After a backup from elsewhere: an id that isn't this widget's here goes.
    fun withStaleCleared(prefs: LauncherPrefs, bound: (Int, String?) -> Boolean): LauncherPrefs =
        edited(prefs) { index, widget ->
            if (widget.id > 0 && !bound(widget.id, widget.provider)) widget.copy(id = -index - 1) else widget
        }

    private fun edited(prefs: LauncherPrefs, change: (Int, FavoriteWidget) -> FavoriteWidget): LauncherPrefs =
        if (of(prefs).isEmpty()) {
            prefs
        } else {
            HomeScreens.withList(prefs) {
                val changed = favorites?.mapIndexed { index, favorite ->
                    favorite.copy(widget = favorite.widget?.let { change(index, it) })
                }
                copy(favorites = changed)
            }
        }

    // One that waited for an id has one again.
    fun boundAgain(favorites: List<Favorite>, waitingId: Int, id: Int): List<Favorite> = favorites.map {
        if (it.widget?.id == waitingId) it.copy(widget = it.widget.copy(id = id)) else it
    }

    // In place of `replaces` (an id) and as large, or last at its own size.
    fun placed(favorites: List<Favorite>, widget: FavoriteWidget, replaces: Int): List<Favorite> {
        if (favorites.none { it.widget?.id == replaces }) return favorites + Favorite(widget = widget)
        return favorites.map {
            val old = it.widget
            if (old?.id == replaces) Favorite(widget = widget.copy(cols = old.cols, rows = old.rows)) else it
        }
    }

    // cell: the home screen's, which a widget's own size is worked out in.
    fun place(
        context: Context, viewModel: LauncherViewModel, added: Pair<Int, AppWidgetProviderInfo>,
        cell: Pair<Int, Int>, replaces: Int
    ) {
        val (id, info) = added
        val prefs = viewModel.state.value.prefs
        val spans = WidgetSizing.defaultSpans(
            context, info, cell.first, cell.second, prefs.home.gridCols, prefs.home.gridRows
        )
        val rows = (spans.second * cell.second / context.dp(FavoritesSection.ROW_DP)).coerceIn(1, MAX_ROWS)
        val label = info.loadLabel(context.packageManager).orEmpty().ifBlank { context.getString(R.string.widget) }
        val widget = FavoriteWidget(id, info.provider.flattenToString(), label, spans.first, rows)
        FavoriteStore.edit(viewModel) { placed(it, widget, replaces) }
    }
}
