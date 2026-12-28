package com.supernova.launcher.modes

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.view.doOnNextLayout
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LabelSections
import com.supernova.launcher.ui.LauncherUiState
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.Motion
import com.supernova.launcher.ui.PlaceSpeech
import com.supernova.launcher.ui.SpokenRole
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.editHomeScreens
import com.supernova.launcher.ui.iconDescription
import com.supernova.launcher.ui.screenRect
import com.supernova.launcher.ui.withNew
import com.supernova.launcher.ui.withPaused

// Nebula: the List launcher on a home screen: what its shelf shows, and the
// letters and the search button in its frame with it (ListFrame).
class ListScreen(
    context: Context,
    private val viewModel: LauncherViewModel,
    icons: ItemIcons,
    private val host: HomePieces.Host
) {

    val list = ListPiece(context)
    val letters = LettersPiece(context)
    val search = SearchPiece(context)
    val frame = ListFrame(context, list, letters, search)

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
        // As the grid says an app: paused, and its badge's count.
        override fun spokenName(app: LaunchableApp): String {
            val paused = viewModel.state.value.pausedApps.isPaused(app.userSerial, app.packageName)
            val count = icons.badgeCount(app.packageName, app.className, app.userSerial)
            val new = count == 0 && icons.isNew(app.packageName, app.className, app.userSerial)
            val name = context.resources.withNew(context.resources.withPaused(app.label, paused), new)
            return context.iconDescription(name, folder = false, count)
        }
        override fun badgeCount(folder: ListRow.Folder): Int = icons.folderBadgeCount(folder.apps)
        override fun bound(view: AppRow, row: ListRow) = touches.speak(view)
    })

    private val order = ListOrder(LabelSections::of, viewModel::sortedApps)
    private val rows: ListRows get() = order.rows
    private val stand = LetterStand(list, { rows }, { settings })
    private var drawn: LauncherUiState? = null
    private var look: ListLook? = null

    // What shows: one letter's apps, or the home rows with a folder open.
    private var letter: String? = null
    private var openFolder: Int? = null

    // The letter a swipe has the list on its way to (turnLetter), until it is
    // there or a finger takes the list elsewhere.
    private var turning: String? = null

    private val speech = PlaceSpeech(list.recycler, R.string.list_favorites)

    // How far down the list the finger was on the letters.
    private var finger = 0f

    // Whether the list is on the page in view. A view is shown on the pages
    // beside it too, which the pager keeps ready.
    private val inView: Boolean get() = list.isShown && viewModel.state.value.pageHas(HomePiece.LIST)

    val onLetter: Boolean get() = letter != null && inView

    val touches: ListTouches =
        ListTouches(list, viewModel, host)

    private val settings: HomeList get() = HomeScreens.list(viewModel.state.value.prefs)
    // A locked shelf only ever shows one letter at a time.
    private val smooth: Boolean get() = settings.letterScroll == LetterScroll.SMOOTH && !settings.scrollLock
    private val animates: Boolean get() = Animations.enabled(viewModel.state.value.prefs)

    init {
        list.recycler.adapter = adapter
        frame.onShown = { if (order.refresh()) redraw() }
        list.backgrounds.spreadBehind(listOf(letters, search))
        val speed = { Animations.factor(viewModel.state.value.prefs) }
        val ticks = { com.supernova.launcher.gesture.GestureTick.onGestures(viewModel.state.value.prefs) }
        list.recycler.addOnItemTouchListener(RowSwiper(list.recycler, touches::swipeAction, speed, ticks))
        val reach = { label: String ->
            if (label != letter) {
                letter = label
                letters.letters.marked = label
                touches.tick()
            }
        }
        list.recycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                // 0 for a jump to a letter, which is marked already.
                if (dy == 0 || letter == null || !smooth) return
                stand.letter()?.let(reach)
            }

            // Scrolled to another letter: said where it stops, not on the way.
            // After a swipe that is the letter it asked for, whichever the
            // rows came to rest on: the next swipe goes on from there.
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                val asked = turning.takeIf { letter != null }
                if (newState != RecyclerView.SCROLL_STATE_SETTLING) turning = null
                if (newState != RecyclerView.SCROLL_STATE_IDLE) return
                asked?.let(reach)
                speak()
            }
        })
        // The room over the letters and under them was the old height's.
        list.onResized = { letter?.let(::show) }
        list.onEmptyTap = { if (letter != null) showHome() }
        letters.letters.animationMs = { Animations.duration(viewModel.state.value.prefs, it) }
        letters.letters.onLetter = { label, y ->
            finger = letters.screenRect().top + y - list.recycler.screenRect().top
            show(label)
        }
        search.button.setOnClickListener { host.openSearch() }
    }

    // recoloured: the wallpaper's colours changed under what is drawn.
    fun onState(state: LauncherUiState, recoloured: Boolean = false) {
        if (HomeScreens.list(state.prefs).favorites == null) {
            // Shown on the state this write brings.
            FavoriteStore.edit(viewModel) { Favorites.seed(LauncherModes.grid(state.model)) }
            return
        }
        val last = drawn
        drawn = state
        // A favorite removed, put back or moved shifts the open folder's place.
        openFolder = openFolder?.let { ListRows.followed(last.favorites, state.favorites, it) }
        order.follow(viewModel.visibleApps(), HomeScreens.list(state.prefs))
        val restyled = recoloured || last == null || last.prefs != state.prefs ||
            last.iconGeneration != state.iconGeneration || last.pausedApps != state.pausedApps
        val before = look?.list
        val now = look?.takeUnless { restyled } ?: ListLook(list.context, state.prefs).also { look = it }
        frame.arrange(now.list)
        list.wear(now)
        letters.wear(state.prefs, now, rows.letters)
        search.wear(state.prefs, now.list.search)
        // Its last app was uninstalled, or hidden.
        if (letter != null && letter !in rows.letters) {
            letter = null
            list.rest(0)
            speak(aloud = false)
        }
        redraw(restyled)
        if (restyled && !now.list.standsAs(before)) letter?.let(::show)
    }

    // Badges moved, or icons changed: only the rows that show one are drawn
    // again, where they are.
    fun refreshIcons(changed: com.supernova.launcher.ui.ChangedApps) =
        adapter.rows.forEachIndexed { index, row -> if (row.shows(changed)) adapter.notifyItemChanged(index, changed) }

    private fun redraw(restyled: Boolean = false) {
        val look = look ?: return
        val shown = letter?.let { if (smooth) rows.allLetters else rows.letter(it) } ?: rows.home(look.list, openFolder)
        adapter.show(shown, look, restyled)
        letters.letters.marked = letter
    }

    // What is open, for a screen reader; true when that is said.
    private fun speak(aloud: Boolean = true): Boolean {
        val folder = openFolder?.let { settings.favorites?.getOrNull(it)?.folder }
        return speech.at(PlaceSpeech.Place(letter, folder), aloud)
    }

    // Its apps come up beside where the finger is, or was, on the letters, or
    // in one long scroll where a letter is set to stand. True when a screen
    // reader is told.
    private fun show(label: String): Boolean {
        letter = label
        openFolder = null
        turning = null
        redraw()
        list.recycler.stopScroll()
        if (smooth) {
            stand.goTo(label, smooth = false)
        } else {
            list.rest(list.lowered(adapter.itemCount, finger))
            list.recycler.scrollToPosition(0)
        }
        return speak()
    }

    // A swipe up or down with one letter's apps there: the next letter's, or
    // the one's before, and at either end nothing. False with no letter open.
    fun turnLetter(next: Boolean): Boolean {
        val to = letter.takeIf { onLetter }?.let { rows.beside(it, next) } ?: return onLetter
        if (smooth && animates) {
            // Marked as it gets there.
            turning = to
            stand.goTo(to, smooth = true)
        } else {
            show(to)
            touches.tick()
            if (animates) {
                list.comeIn(if (next) 1 else -1, Animations.duration(viewModel.state.value.prefs, FADE_MS))
            }
        }
        return true
    }

    private fun showHome(aloud: Boolean = true) {
        val fade = letter != null && animates
        val folder = list.folderRead().takeIf { aloud }
        letter = null
        openFolder = null
        redraw()
        speak(aloud)
        folder?.let { row -> list.recycler.doOnNextLayout { SpokenRole.readFrom(row) } }
        list.rest(0)
        list.recycler.scrollToPosition(0)
        if (!fade) return
        list.recycler.alpha = 0f
        list.recycler.animate().alpha(1f)
            .setDuration(Animations.duration(viewModel.state.value.prefs, FADE_MS)).start()
    }

    // Whether a letter's apps or a folder show, which Back closes. The side
    // edges then go to Back rather than to flipping pages (HomeEdgeSwipes).
    val opened: Boolean get() = (letter != null || openFolder != null) && inView

    // A letter's apps, an open folder and a scrolled list each go first.
    // False when there was nothing to go back from.
    fun back(animate: Boolean = true): Boolean {
        val opened = letter != null || openFolder != null
        val scrolled = list.recycler.canScrollVertically(-1)
        if (opened) showHome(aloud = animate) else if (scrolled) list.scrollTo(0, smooth = animate && animates)
        return opened || scrolled
    }

    // Whether every app is in the list, which then stands in for the drawer.
    // Not while it is locked: there is no scrolling down to them.
    val hasAllApps: Boolean get() = settings.allApps && !settings.scrollLock && inView

    fun showAllApps() {
        if (letter != null) showHome(aloud = false)
        val first = adapter.rows.indexOfFirst { it is ListRow.Letter || it is ListRow.App }
        if (first >= 0) list.scrollTo(first, smooth = animates)
    }

    private fun toggleFolder(folder: ListRow.Folder) {
        openFolder = folder.index.takeUnless { folder.open }
        redraw()
        speak()
    }

    private companion object {
        const val FADE_MS = 160L
    }
}

private val LauncherUiState?.favorites: List<Favorite>
    get() = this?.let { HomeScreens.list(it.prefs).favorites }.orEmpty()

// Another letter's apps. from: 1 up from below, -1 down from above.
private fun ListPiece.comeIn(from: Int, ms: Long) {
    recycler.alpha = 0f
    recycler.translationY = from * dp(TURN_DP).toFloat()
    recycler.animate().alpha(1f).translationY(0f).setInterpolator(Motion.OUT).setDuration(ms).start()
}

private const val TURN_DP = 32

// Writes the favorites, from wherever they are edited.
object FavoriteStore {
    fun holds(viewModel: LauncherViewModel, app: LaunchableApp): Boolean =
        Favorites.has(HomeScreens.list(viewModel.state.value.prefs).favorites.orEmpty(), AppKeys.of(app))

    fun toggle(viewModel: LauncherViewModel, app: LaunchableApp) =
        edit(viewModel) { Favorites.toggled(it, AppKeys.of(app)) }

    fun edit(viewModel: LauncherViewModel, change: (List<Favorite>) -> List<Favorite>) =
        viewModel.editHomeScreens { prefs ->
            HomeScreens.withList(prefs) { copy(favorites = change(favorites.orEmpty())) }
        }
}
