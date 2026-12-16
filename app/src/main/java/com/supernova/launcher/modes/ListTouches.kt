package com.supernova.launcher.modes

import android.view.HapticFeedbackConstants
import android.view.View
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel

// What a press on the A-Z list does: a tap, a hold and a swipe on a
// row, and which swipes the list keeps from the home screen's gestures.
class ListTouches(
    private val view: ListPiece,
    private val viewModel: LauncherViewModel,
    private val host: HomePieces.Host
) {

    private val list: HomeList get() = HomeScreens.list(viewModel.state.value.prefs)

    // x, y: in the list. Up and down only as far as it scrolls: past that a
    // swipe is the home screen's, or turns the letter (HomePieces.takes).
    fun claims(x: Float, y: Float) = HomePieces.Claims(
        up = view.recycler.canScrollVertically(1),
        down = view.recycler.canScrollVertically(-1),
        sideways = view.itemAt(x, y) is AppRow && (list.swipeLeft != RowSwipe.NONE || list.swipeRight != RowSwipe.NONE)
    )

    // Another letter reached.
    fun tick() {
        if (list.letters.haptic) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun tap(from: View, row: ListRow) {
        row.app?.let { host.launch(it, from) }
    }

    fun hold(from: View, row: ListRow) {
        if (row is ListRow.Folder) host.editFavorites() else row.app?.let { host.holdApp(from, it) }
    }

    fun swipeAction(row: AppRow, toRight: Boolean): (() -> Unit)? {
        val action = if (toRight) list.swipeRight else list.swipeLeft
        val app = row.shown?.app.takeIf { action != RowSwipe.NONE }
        return app?.let { { run(action, it, row) } }
    }

    private fun run(action: RowSwipe, app: LaunchableApp, row: AppRow) {
        when (action) {
            RowSwipe.NONE -> Unit
            RowSwipe.MENU -> host.openMenu(row, app)
            RowSwipe.FAVORITE -> FavoriteStore.toggle(viewModel, app)
            RowSwipe.APP_INFO -> appInfo(app)
            RowSwipe.HIDE -> viewModel.setAppHidden(app, true)
        }
    }

    // Nebula: a locked app's info opens only after the unlock, as its row does.
    private fun appInfo(app: LaunchableApp) {
        val open = { viewModel.appCatalog().openAppInfo(app.packageName, app.className, app.userSerial) }
        val activity = view.context as? android.app.Activity
        val guarded = activity != null &&
            com.supernova.launcher.ui.PackageLock.guard(activity, viewModel, app.userSerial, app.packageName, open)
        if (!guarded) open()
    }
}
