package com.supernova.launcher.modes

import android.view.View
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel

// What a press on the A-Z list does: a tap, a hold and a swipe on a
// row, and which swipes the list keeps from the home screen's gestures.
class ListTouches(
    private val view: ListPiece,
    private val viewModel: LauncherViewModel,
    private val host: HomePieces.Host,
    private val rowAt: (Int) -> ListRow?,
    // Whether one letter's apps show.
    private val onLetter: () -> Boolean
) {

    private val list: HomeList get() = HomeScreens.list(viewModel.state.value.prefs)

    // x, y: in the list.
    fun claims(x: Float, y: Float) = HomePieces.Claims(
        up = view.recycler.canScrollVertically(1),
        down = onLetter() || view.recycler.canScrollVertically(-1),
        sideways = !view.isEmptyAt(x, y) && (list.swipeLeft != RowSwipe.NONE || list.swipeRight != RowSwipe.NONE)
    )

    fun tap(from: View, row: ListRow) {
        appOf(row)?.let { host.launch(it, from) }
    }

    fun hold(from: View, row: ListRow) {
        if (row is ListRow.Folder) host.editFavorites() else appOf(row)?.let { host.holdApp(from, it) }
    }

    fun swipeAction(position: Int, toRight: Boolean): (() -> Unit)? {
        val action = if (toRight) list.swipeRight else list.swipeLeft
        val app = appOf(rowAt(position)).takeIf { action != RowSwipe.NONE }
        return app?.let { { run(action, it, position) } }
    }

    private fun run(action: RowSwipe, app: LaunchableApp, position: Int) {
        when (action) {
            RowSwipe.NONE -> Unit
            RowSwipe.MENU ->
                view.recycler.findViewHolderForAdapterPosition(position)?.let { host.openMenu(it.itemView, app) }
            RowSwipe.FAVORITE -> FavoriteStore.toggle(viewModel, app)
            RowSwipe.APP_INFO -> viewModel.appCatalog().openAppInfo(app.packageName, app.className, app.userSerial)
            RowSwipe.HIDE -> viewModel.setAppHidden(app, true)
        }
    }

    private fun appOf(row: ListRow?): LaunchableApp? = when (row) {
        is ListRow.Fav -> row.app
        is ListRow.Member -> row.app
        is ListRow.App -> row.app
        else -> null
    }
}
