package com.supernova.launcher.modes

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.View
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LabelSections
import com.supernova.launcher.ui.LauncherUiState
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.screenRect

// Nebula: the A-Z list on the launcher: what its rows show, and the letters
// and the search button that go with it.
class ListScreen(
    context: Context,
    private val viewModel: LauncherViewModel,
    icons: ItemIcons,
    private val host: HomePieces.Host
) {

    val list = ListPiece(context)
    val letters = LettersPiece(context)
    val search = SearchPiece(context)

    private val listIcons = ListIcons(viewModel, icons)
    private val adapter: HomeListAdapter = HomeListAdapter(object : HomeListAdapter.Host {
        override fun icon(app: LaunchableApp, onLate: () -> Unit): Drawable? = listIcons.of(app, onLate)
        override fun folderIcon(folder: ListRow.Folder, onLate: () -> Unit): Drawable = listIcons.of(folder, onLate)
        override fun onTap(view: View, row: ListRow) {
            if (row is ListRow.Folder) toggleFolder(row) else touches.tap(view, row)
        }
        override fun onHold(view: View, row: ListRow) = touches.hold(view, row)
        override fun widget(widget: FavoriteWidget): View? = host.widgetView(widget.id)?.apply {
            setOnLongClickListener {
                host.editFavorites()
                true
            }
        }
        override fun onMissing(widget: FavoriteWidget) = host.addWidget(widget)
    })

    private var rows = ListRows(emptyList(), LabelSections::of)
    private var shownApps: List<LaunchableApp>? = null
    private var drawn: LauncherUiState? = null
    private var look: ListLook? = null

    // What shows: one letter's apps, or the home rows with a folder open.
    private var letter: String? = null
    private var openFolder: Int? = null

    // What a press on the list does.
    val touches: ListTouches =
        ListTouches(list, viewModel, host, onLetter = { letter != null })

    private val settings: HomeList get() = HomeScreens.list(viewModel.state.value.prefs)
    private val animates: Boolean get() = Animations.enabled(viewModel.state.value.prefs)

    init {
        list.recycler.adapter = adapter
        list.backgrounds.spreadBehind(listOf(letters, search))
        list.recycler.addOnItemTouchListener(RowSwiper(list.recycler, touches::swipeAction))
        list.onEmptyTap = { if (letter != null) showHome() }
        letters.letters.animationMs = { Animations.duration(viewModel.state.value.prefs, it) }
        letters.letters.onLetter = ::showLetter
        search.button.setOnClickListener { host.openSearch() }
    }

    fun onState(state: LauncherUiState) {
        if (HomeScreens.list(state.prefs).favorites == null) {
            // Shown on the state this write brings.
            FavoriteStore.edit(viewModel) { Favorites.seed(LauncherModes.grid(state.model)) }
            return
        }
        val last = drawn
        drawn = state
        val apps = viewModel.visibleApps()
        if (apps !== shownApps) {
            shownApps = apps
            rows = ListRows(apps, LabelSections::of)
        }
        val restyled = last == null || last.prefs != state.prefs || last.iconGeneration != state.iconGeneration ||
            last.pausedApps != state.pausedApps
        val now = look?.takeUnless { restyled } ?: ListLook(list.context, state.prefs).also { look = it }
        list.wear(now)
        letters.wear(state.prefs, now, rows.letters)
        search.wear(state.prefs)
        // Its last app was uninstalled, or hidden.
        if (letter !in rows.letters) letter = null
        redraw(restyled)
    }

    // A badge moved: only the icons change.
    fun refreshIcons() = adapter.notifyItemRangeChanged(0, adapter.itemCount)

    private fun redraw(restyled: Boolean = false) {
        val look = look ?: return
        val shown = letter?.let(rows::letter) ?: rows.home(look.list, openFolder)
        adapter.show(shown, look, restyled)
        letters.letters.marked = letter
    }

    // y: where on the letters the finger is; the apps come up beside it.
    private fun showLetter(label: String, y: Float) {
        letter = label
        openFolder = null
        redraw()
        list.recycler.stopScroll()
        val finger = letters.screenRect().top + y - list.recycler.screenRect().top
        list.rest(list.lowered(adapter.itemCount, settings, finger))
        list.recycler.scrollToPosition(0)
    }

    private fun showHome() {
        val fade = letter != null && animates
        letter = null
        openFolder = null
        redraw()
        list.rest(0)
        list.recycler.scrollToPosition(0)
        if (!fade) return
        list.recycler.alpha = 0f
        list.recycler.animate().alpha(1f)
            .setDuration(Animations.duration(viewModel.state.value.prefs, FADE_MS)).start()
    }

    // A letter's apps, an open folder and a scrolled list each go first.
    // False when there was nothing to go back from.
    fun back(animate: Boolean = true): Boolean {
        val opened = letter != null || openFolder != null
        val scrolled = list.recycler.canScrollVertically(-1)
        if (opened) showHome() else if (scrolled) list.scrollTo(0, smooth = animate && animates)
        return opened || scrolled
    }

    // Whether every app is in the list, which then stands in for the drawer.
    val hasAllApps: Boolean get() = settings.allApps && list.isShown

    fun showAllApps() {
        if (letter != null) showHome()
        val first = adapter.rows.indexOfFirst { it is ListRow.Letter || it is ListRow.App }
        if (first >= 0) list.scrollTo(first, smooth = animates)
    }

    private fun toggleFolder(folder: ListRow.Folder) {
        openFolder = folder.index.takeUnless { folder.open }
        redraw()
    }

    private companion object {
        const val FADE_MS = 160L
    }
}

// Writes the favorites, from wherever they are edited.
object FavoriteStore {
    fun holds(viewModel: LauncherViewModel, app: LaunchableApp): Boolean =
        Favorites.has(HomeScreens.list(viewModel.state.value.prefs).favorites.orEmpty(), AppKeys.of(app))

    fun toggle(viewModel: LauncherViewModel, app: LaunchableApp) =
        edit(viewModel) { Favorites.toggled(it, AppKeys.of(app)) }

    fun edit(viewModel: LauncherViewModel, change: (List<Favorite>) -> List<Favorite>) {
        val prefs = HomeScreens.withList(viewModel.state.value.prefs) { copy(favorites = change(favorites.orEmpty())) }
        viewModel.set(Pref.homeScreens, prefs.homeScreens)
    }
}
