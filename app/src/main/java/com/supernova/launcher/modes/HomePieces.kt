package com.supernova.launcher.modes

import android.content.Context
import android.view.View
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.ui.DrawerController
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherUiState
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.screenRect

// Nebula: the pieces of the launcher mode that shows (HomePiece), on the home
// screen among the widgets. The workspace places and sizes them; this makes
// their views, keeps them up to date and tells the home screen's gestures
// which swipes are theirs. With the grid showing it does nothing.
class HomePieces(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val icons: ItemIcons,
    private val host: Host
) {

    interface Host {
        fun launch(app: LaunchableApp, from: View)
        // The app's menu while it is held, and after a swipe.
        fun holdApp(view: View, app: LaunchableApp)
        fun openMenu(view: View, app: LaunchableApp)
        // The piece's own menu, and its drag.
        fun holdPiece(view: View, item: LauncherItem)
        fun editFavorites()
        // A favorite widget, or null when its id is no longer bound.
        fun widgetView(id: Int): View?
        // One more, or one in the place of a widget that can't be shown.
        fun addWidget(missing: FavoriteWidget?)
        fun openSearch()
        fun openDrawer()
        fun indexList(width: () -> Int): DrawerController.IndexAppList
    }

    // The swipes a press keeps from the home screen's gestures.
    class Claims(val up: Boolean = false, val down: Boolean = false, val sideways: Boolean = false)

    private val listScreen = lazy { ListScreen(context, viewModel, icons, host) }
    private val index = lazy { IndexPiece(context, viewModel, host) }

    val mode: LauncherMode get() = HomeScreens.mode(viewModel.state.value.prefs)

    // A piece's view: one each, moved to wherever its page is bound. Null for
    // an item that is no piece.
    fun viewFor(item: LauncherItem): View? {
        val piece = item.homePiece ?: return null
        val view = when (piece) {
            HomePiece.LIST -> listScreen.value.list
            HomePiece.LETTERS -> listScreen.value.letters
            HomePiece.SEARCH -> listScreen.value.search
            HomePiece.INDEX -> index.value
        }
        view.onHold = { host.holdPiece(it, item) }
        return view
    }

    fun onState(state: LauncherUiState) {
        when (mode) {
            LauncherMode.GRID -> Unit
            LauncherMode.LIST -> listScreen.value.onState(state)
            LauncherMode.INDEX -> index.value.wear(state.prefs)
        }
    }

    fun refreshIcons() {
        when (mode) {
            LauncherMode.GRID -> Unit
            LauncherMode.LIST -> listScreen.value.refreshIcons()
            LauncherMode.INDEX -> index.value.redrawIcons()
        }
    }

    // Back, and a press of Home: whatever is open or scrolled goes first.
    // False when nothing was.
    fun back(animate: Boolean = true): Boolean = when (mode) {
        LauncherMode.GRID -> false
        LauncherMode.LIST -> listScreen.value.back(animate)
        LauncherMode.INDEX -> index.value.back()
    }

    // A press of Home, or the launcher left for an app. True when going back
    // was all the press was for, so its action stays out of it. The favorites
    // are the list's home page: keepPage leaves it where it is, and with Only
    // on favorites off the action runs from anywhere in it.
    fun home(animate: Boolean, keepPage: Boolean): Boolean {
        if (mode != LauncherMode.LIST) return back(animate)
        return !keepPage && back(animate) && viewModel.state.value.prefs.homeButtonOnMainPage
    }

    // What opening the app drawer comes to with every app in the list. False
    // where the drawer has them.
    fun showAllApps(): Boolean {
        val shows = replacesDrawer
        if (shows) listScreen.value.showAllApps()
        return shows
    }

    // A swipe anywhere on the home screen that the list has a use for before
    // what the gesture is set to.
    fun takes(gesture: Gesture): Boolean {
        val vertical = gesture == Gesture.SWIPE_UP || gesture == Gesture.SWIPE_DOWN
        return mode == LauncherMode.LIST && vertical &&
            listScreen.value.turnLetter(next = gesture == Gesture.SWIPE_UP)
    }

    // Whether a swipe up can't pull the app drawer in.
    val holdsDrawerPull: Boolean
        get() = replacesDrawer || mode == LauncherMode.LIST && listScreen.value.onLetter

    private val replacesDrawer: Boolean get() = mode == LauncherMode.LIST && listScreen.value.hasAllApps

    // For a press there, in the screen's coordinates.
    fun claims(x: Float, y: Float): Claims = when (mode) {
        LauncherMode.GRID -> Claims()
        LauncherMode.LIST -> listScreen.value.let { screen ->
            if (screen.letters.holds(x, y)) {
                Claims(up = true, down = true, sideways = true)
            } else if (screen.list.holds(x, y)) {
                val at = screen.list.screenRect()
                screen.touches.claims(x - at.left, y - at.top)
            } else {
                Claims()
            }
        }
        LauncherMode.INDEX -> index.value.takeIf { it.holds(x, y) }
            ?.let { Claims(up = it.canScroll(1), down = it.canScroll(-1)) } ?: Claims()
    }

    private fun View.holds(x: Float, y: Float): Boolean = isShown && screenRect().contains(x.toInt(), y.toInt())
}
