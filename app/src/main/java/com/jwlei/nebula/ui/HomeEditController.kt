package com.jwlei.nebula.ui

import android.appwidget.AppWidgetProviderInfo
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.databinding.ActivityLauncherBinding
import com.jwlei.nebula.modes.EditBar
import com.jwlei.nebula.ui.theme.AccentTheme

// Long-press edit mode. Nebula: the home pages become small home screens in a
// row (EditStage), with a row under them for the page in view and a bar of
// actions (EditControls); Widgets opens the sheet of widgets and shortcuts
// (EditWidgetSheet). The pages stay live and can still be swiped, and past the
// last one an add-page slot rides along: its "+" opens a real page there and
// leaves edit mode on it.
class HomeEditController(
    private val activity: AppCompatActivity,
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    private val host: Host
) {
    interface Host {
        fun currentPage(): Int
        fun defaultPage(): Int
        fun setDefaultPage(page: Int)
        fun openWallpapers()
        fun openSettings()

        // Nebula: Desktop previews, edit mode closed first.
        fun openAllPages()
        fun pickWidget(info: AppWidgetProviderInfo)
        // A widget long-pressed in the sheet; true picks it up for a drag.
        fun dragWidget(info: AppWidgetProviderInfo, preview: View): Boolean
        // A shortcut row long-pressed in the sheet; true picks it up.
        fun dragShortcut(target: ShortcutTarget, icon: View): Boolean
        fun pickShortcut(target: ShortcutTarget)
        fun cellSizePx(): Pair<Int, Int>
        fun grid(): Pair<Int, Int>
        fun cancelPageDrag()

        // Nebula: edit mode is about to open and draw the home screen's
        // chrome: a dock that folds is folded first (DockFold).
        fun beforeEnter()

        // Nebula: the pages are at rest at full size: the person's own scroll
        // effect again, which edit mode puts off (EditStage.show).
        fun restoreScrollEffect()

        // The add-page slot past the last page: shown for the length of edit
        // mode; onAddPage while the pager sits on it. addPageFromSlot asks
        // for the page it stands for, and runs `then` once edit mode has
        // closed on that page. addPage: the same, with edit mode kept open.
        fun setAddPageSlot(show: Boolean)
        fun pageCount(): Int
        fun removeCurrentPage()
        fun onAddPage(): Boolean
        fun addPageFromSlot(then: (() -> Unit)?)
        fun addPage()
    }

    var isOpen = false
        private set

    // The dock, the search bar and the page dots, out of the way meanwhile.
    val homeChrome = EditHomeChrome(binding) { isOpen }

    // Made on first use.
    private var controls: EditControls? = null
    var stage: EditStage? = null
        private set

    private val systemBars = EditSystemBars(activity, binding)
    private val sheet = EditWidgetSheet(activity, binding, viewModel, host, ::leaveFor, ::onSheetTurned)

    // Whether the controls stand as for a locked layout.
    private var locked = false
    private var bars = Insets.NONE

    // Nebula: what is no empty area around the pages (AroundPageTaps).
    val takenPlaces: List<View>
        get() = controls?.all.orEmpty() + binding.editSheetScrim + binding.editWidgetSheet

    // A removed page's Undo bar stands over the row it was removed from.
    val undoAnchor: View get() = controls?.undoAnchor ?: binding.dockBar

    val pageDots: EditPageDots? get() = controls?.pageDots

    val scrollsPages: Boolean get() = Animations.scrollPages(viewModel.state.value.prefs)

    private val taps = object : EditControls.Taps {
        private fun refused(what: Int, then: () -> Unit): Boolean =
            DesktopLock.refused(activity, viewModel, Asked(activity.getString(what)), then)

        override fun done() = exit()

        override fun home(button: View) {
            // The slot isn't a page to make home.
            if (host.onAddPage() || refused(R.string.edit_home_page) { home(button) }) return
            val page = host.currentPage()
            host.setDefaultPage(page)
            button.announceForAccessibility(activity.getString(R.string.edit_home_page_set))
            // Saved in the background, so the stored home page is still the
            // old one here.
            showRow(home = page)
        }

        override fun removePage() {
            if (refused(R.string.remove_page) { removePage() }) return
            if (!host.onAddPage() && host.pageCount() > 1) host.removeCurrentPage()
        }

        override fun addPage() = host.addPage()

        override fun widgets() {
            if (!refused(R.string.widgets_row) { sheet.open() }) sheet.open()
        }

        override fun wallpapers() {
            exit()
            host.openWallpapers()
        }

        // At once: Desktop previews draws the pages, at rest and full size.
        override fun allPages() {
            exit(animate = false)
            host.openAllPages()
        }

        override fun lock(chip: TextView) {
            if (locked) {
                DesktopLock.refused(activity, viewModel)
            } else {
                EditLockChip.lock(chip, viewModel)
                onLockChanged(locked = true)
            }
        }

        override fun settings() {
            exit()
            host.openSettings()
        }
    }

    init {
        // Edge-to-edge: the sheet runs under the navigation bar, and the
        // controls keep clear of every bar.
        ViewCompat.setOnApplyWindowInsetsListener(binding.editWidgetSheet) { _, insets ->
            val now = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val moved = now != bars
            bars = now
            sheet.fit(now, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom)
            if (moved) layOut()
            insets
        }
        // The window can change after the insets land (first layout, rotation,
        // split screen); the sheet and the controls follow it.
        binding.root.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (bottom - top != oldBottom - oldTop || right - left != oldRight - oldLeft) {
                binding.root.post {
                    sheet.fitHeight()
                    layOut()
                }
            }
        }
    }

    // A pick from the sheet lands on the current page. On the add-page slot
    // that page doesn't exist yet: it is asked for first, the way the "+"
    // asks, and the pick runs once edit mode has closed on it.
    private fun leaveFor(action: () -> Unit) {
        if (host.onAddPage()) {
            host.addPageFromSlot(action)
        } else {
            exit()
            action()
        }
    }

    fun enter() {
        if (isOpen) return
        host.beforeEnter()
        isOpen = true
        val prefs = viewModel.state.value.prefs
        locked = prefs.home.desktopLocked
        val shown = controls ?: EditControls.inflate(
            binding.editModeStub, viewModel, ::isOpen, { onLockChanged(locked = false) }, leave = { exit() }
        ).also {
            it.onTaps(::isOpen, taps)
            controls = it
        }
        if (stage == null) stage = EditStage(binding, homeChrome).also { homeChrome.onDrawn = it::redraw }
        // Locked, no page is added.
        host.setAddPageSlot(!locked)
        val fadeMs = Animations.duration(prefs, FADE_MS)
        homeChrome.hide(fadeMs)
        systemBars.enter()
        shown.show(AccentTheme.color(activity, prefs), EditBar.of(prefs), fadeMs)
        shown.showLock(locked)
        showRow()
    }

    // animate = false: everything is back at once, for a reset nobody sees.
    fun exit(animate: Boolean = true) {
        if (!isOpen) return
        isOpen = false
        host.cancelPageDrag()
        sheet.close(animate)
        val prefs = viewModel.state.value.prefs
        val fadeMs = if (animate) Animations.duration(prefs, FADE_MS) else 0L
        controls?.reachable(true)
        binding.workspacePager.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        controls?.hide(fadeMs) { !isOpen }
        host.setAddPageSlot(false)
        homeChrome.show(fadeMs)
        systemBars.exit(prefs)
        stage?.hide(if (animate) Animations.duration(prefs, ZOOM_MS) else 0L) {
            homeChrome.reveal()
            host.restoreScrollEffect()
        }
    }

    // Back closes the widgets sheet first.
    fun back() = if (sheet.isOpen) sheet.close() else exit()

    // Whether a touch is the press of a gesture on the controls or the sheet,
    // rather than on the page under them.
    fun pressOnChrome(ev: MotionEvent): Boolean {
        if (ev.actionMasked != MotionEvent.ACTION_DOWN) return false
        val place = Rect()
        return takenPlaces.any { view ->
            view.isShown && view.getGlobalVisibleRect(place) && place.contains(ev.rawX.toInt(), ev.rawY.toInt())
        }
    }

    // Another page in view, or pages come and gone.
    fun onPageChanged() {
        if (isOpen) showRow()
    }

    // The lock changed with edit mode open (the padlock, the Lock home
    // action, or its padlock held): all ends as if edit mode
    // had opened that way.
    fun onLockChanged(locked: Boolean) {
        if (!isOpen || this.locked == locked) return
        this.locked = locked
        if (locked) sheet.close()
        host.setAddPageSlot(!locked)
        controls?.showLock(locked)
        showRow()
    }

    private fun showRow(home: Int = host.defaultPage()) {
        val pages = host.pageCount()
        val page = if (host.onAddPage()) pages else host.currentPage()
        controls?.showRow(EditRowState(page, pages, home, locked, LauncherRepository.MAX_PAGES))
        layOut()
    }

    private fun layOut() {
        val root = binding.root
        if (!isOpen || root.width <= 0 || root.height <= 0) return
        val room = EditRoom(
            root.width, root.height, EditRoom.Bars(bars.left, bars.top, bars.right, bars.bottom),
            root.resources.displayMetrics.density, root.layoutDirection == View.LAYOUT_DIRECTION_RTL
        )
        val card = controls?.layOut(room) ?: return
        stage?.show(card, Animations.duration(viewModel.state.value.prefs, ZOOM_MS))
    }

    // The widgets sheet opened or closed over the pages and the controls,
    // which a screen reader can't reach under it.
    private fun onSheetTurned() {
        if (!isOpen) return
        controls?.reachable(!sheet.isOpen)
        binding.workspacePager.importantForAccessibility = if (sheet.isOpen) {
            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        } else {
            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        }
        systemBars.overSheet(light = sheet.isOpen && sheet.isLight)
    }

    private companion object {
        const val ZOOM_MS = Motion.MEDIUM_MS
        const val FADE_MS = Motion.SHORT_MS
    }
}

// What comes and goes eases out, quicker than the page's zoom, which moves
// what is already there and keeps its own curve.
internal fun View.fade(alpha: Float, durationMs: Long, end: () -> Unit = {}) {
    animate().cancel()
    if (durationMs <= 0L) {
        this.alpha = alpha
        end()
    } else {
        animate().alpha(alpha).setDuration(durationMs).setInterpolator(Motion.OUT).withEndAction(end).start()
    }
}
