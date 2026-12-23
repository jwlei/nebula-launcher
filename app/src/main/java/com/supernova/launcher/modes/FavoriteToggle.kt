package com.supernova.launcher.modes

import android.view.View
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PillBar
import com.supernova.launcher.ui.UndoBar
import com.supernova.launcher.ui.dp

// Nebula: an app put on the list's favorites or taken off, from its menu or
// by a swipe. Taken off, a bar has the way back to the place it had.
internal object FavoriteToggle {

    // host: a view of the window the bar shows in. sayAdded: for a swipe, as
    // no row names what it does and the new favorite may be out of sight.
    fun run(host: View, viewModel: LauncherViewModel, app: LaunchableApp, sayAdded: Boolean) {
        val prefs = viewModel.state.value.prefs
        val key = AppKeys.of(app)
        val place = HomeScreens.list(prefs).favorites.orEmpty().indexOfFirst { it.app == key }
        FavoriteStore.toggle(viewModel, app)
        if (place < 0) {
            val said = host.context.getString(R.string.list_favorite_added, app.label)
            if (sayAdded) PillBar.make(host, said, Snackbar.LENGTH_SHORT).show()
        } else if (UndoBar.afterRemove(prefs)) {
            val said = host.context.getString(R.string.list_favorite_dropped, app.label)
            UndoBar.make(host, said, elevationPx = host.dp(UndoBar.OVER_OVERLAYS_DP)) {
                FavoriteStore.edit(viewModel) { putBack(it, key, place) }
            }.show()
        }
    }

    // At its old place, or last where the list has become shorter since.
    fun putBack(favorites: List<Favorite>, key: String, place: Int): List<Favorite> =
        if (Favorites.has(favorites, key)) {
            favorites
        } else {
            favorites.toMutableList().apply { add(place.coerceAtMost(size), Favorite(app = key)) }
        }
}
