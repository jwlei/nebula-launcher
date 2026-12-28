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

internal fun LauncherUiState.pageHas(piece: HomePiece): Boolean =
    model.items.any { it.page == currentPage && it.homePiece == piece }

// A piece sent back by its own goBack, given whether that is to be seen. One
// on another page goes back too, at once and unsaid, but that is not what the
// press was for: false, and it goes on to do its own.
internal fun LauncherUiState.wentBack(piece: HomePiece, animate: Boolean, goBack: (seen: Boolean) -> Boolean): Boolean {
    val inView = pageHas(piece)
    return goBack(animate && inView) && inView
}

// Nebula: makes the views of the shown launcher mode's pieces (HomePiece),
// keeps them up to date and tells the home screen's gestures which swipes are
// theirs; the workspace places and sizes them. The List launcher can also stand
// on another mode's home screen, put there from the widget picker
// (ListLauncherProvider). With no piece showing this does nothing.
class HomePieces(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val icons: ItemIcons,
    private val host: Host,
    // The home search bar tapped, where it is a piece (BarPiece).
    private val tapBar: (View) -> Unit = {}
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
    private val bar = lazy { BarPiece(context, { viewModel.state.value.prefs }, tapBar) }

    // What a layout from before the List launcher was one frame still names,
    // until ListFrameMerge has had it: drawn as nothing.
    private val retired = lazy { HomePieceFrame(context) }

    val mode: LauncherMode get() = HomeScreens.mode(viewModel.state.value.prefs)

    // Whether the List launcher is on the home screen that shows: the List
    // style's own, or put on another's.
    private var listOnHome = false
    val listShows: Boolean get() = mode == LauncherMode.LIST || listOnHome

    // One view each, moved to wherever its page is bound.
    fun viewFor(item: LauncherItem): View? {
        val piece = item.homePiece ?: return null
        val view = when (piece) {
            HomePiece.LIST -> listScreen.value.frame
            HomePiece.LETTERS, HomePiece.SEARCH -> retired.value
            HomePiece.INDEX -> index.value
            HomePiece.BAR -> bar.value.also { it.wear(viewModel.state.value.prefs) }
        }
        view.onHold = { host.holdPiece(it, item) }
        return view
    }

    fun onState(state: LauncherUiState) {
        listOnHome = state.model.items.any { it.homePiece == HomePiece.LIST }
        if (listShows) listScreen.value.onState(state)
        if (mode == LauncherMode.INDEX) index.value.wear(state.prefs)
        if (bar.isInitialized()) bar.value.wear(state.prefs)
    }

    // The wallpaper's colours changed, which no state need follow: what is
    // drawn on them wears the new ones here.
    fun invalidateStyle() {
        val state = viewModel.state.value
        if (bar.isInitialized()) {
            bar.value.forget()
            bar.value.wear(state.prefs)
        }
        if (listShows && listScreen.isInitialized()) listScreen.value.onState(state, recoloured = true)
        if (mode == LauncherMode.INDEX && index.isInitialized()) index.value.wear(state.prefs)
    }

    fun refreshIcons(changed: com.supernova.launcher.ui.ChangedApps) {
        if (listShows) listScreen.value.refreshIcons(changed)
        if (mode == LauncherMode.INDEX) index.value.redrawIcons(changed)
    }

    // Back, and a press of Home: whatever is open or scrolled goes first.
    // False when nothing on the page in view was.
    fun back(animate: Boolean = true): Boolean {
        val state = viewModel.state.value
        val indexBack = mode == LauncherMode.INDEX &&
            state.wentBack(HomePiece.INDEX, animate) { index.value.back(aloud = it) }
        return indexBack || listShows && state.wentBack(HomePiece.LIST, animate) { listScreen.value.back(it) }
    }

    // Whether something is open that Back closes: a letter, a folder, or the
    // Index's hidden apps. Not a scrolled list, so the side edges still flip
    // pages over one.
    val canGoBack: Boolean
        get() = indexCanGoBack || listShows && listScreen.value.opened

    private val indexCanGoBack: Boolean
        get() = mode == LauncherMode.INDEX && index.value.canGoBack && viewModel.state.value.pageHas(HomePiece.INDEX)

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
        return listShows && vertical && listScreen.value.turnLetter(next = gesture == Gesture.SWIPE_UP)
    }

    // Whether a swipe up can't pull the app drawer in.
    val holdsDrawerPull: Boolean
        get() = replacesDrawer || listShows && listScreen.value.onLetter

    private val replacesDrawer: Boolean get() = mode == LauncherMode.LIST && listScreen.value.hasAllApps

    // For a press there, in the screen's coordinates.
    fun claims(x: Float, y: Float): Claims {
        val onIndex = if (mode == LauncherMode.INDEX) index.value.takeIf { it.holds(x, y) } else null
        val screen = listScreen.takeIf { listShows }?.value
        return when {
            onIndex != null -> Claims(up = onIndex.canScroll(1), down = onIndex.canScroll(-1))
            screen == null -> Claims()
            screen.letters.holds(x, y) -> Claims(up = true, down = true, sideways = true)
            screen.list.holds(x, y) -> {
                val at = screen.list.screenRect()
                screen.touches.claims(x - at.left, y - at.top)
            }
            else -> Claims()
        }
    }

    private fun View.holds(x: Float, y: Float): Boolean = isShown && screenRect().contains(x.toInt(), y.toInt())
}
