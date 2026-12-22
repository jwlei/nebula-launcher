package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.supernova.launcher.R
import com.supernova.launcher.appGraph
import com.supernova.launcher.databinding.ActivityLauncherBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Edit mode's sheet of widgets and shortcuts per app. Nebula: it opens from
// the Widgets action over the pages, part way up, and closing it (a swipe
// down, Back, a tap over it) leaves edit mode open.
class EditWidgetSheet(
    private val activity: AppCompatActivity,
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    private val host: HomeEditController.Host,
    // Closes edit mode and runs a pick on the page in view.
    private val leaveFor: (() -> Unit) -> Unit,
    // Opened or closed, whichever way.
    private val onTurned: () -> Unit
) {
    var isOpen = false
        private set

    // Whether the sheet's own color is a light one, for the bar's buttons.
    var isLight = false
        private set

    private val sheet get() = binding.editWidgetSheet
    private val scrim get() = binding.editSheetScrim
    private var topBar = 0

    private val behavior: BottomSheetBehavior<*> =
        BottomSheetBehavior.from(binding.editWidgetSheet).apply {
            isHideable = true
            // Nebula (decision of 18 December): a swipe down closes the sheet
            // from any height; it no longer stops part way on the way.
            skipCollapsed = true
            peekHeight = 0
            // Left to look after the gesture bar's inset, the behavior puts its
            // own insets listener on the sheet at its first layout, in place of
            // HomeEditController's: edit mode then kept the bars it started
            // with through a rotation, and never heard of the keyboard.
            isGestureInsetBottomIgnored = true
            state = BottomSheetBehavior.STATE_HIDDEN
            keepOutWhileHidden()
        }

    private val adapter = WidgetPickerAdapter(
        // Nebula: a private app's widget after its lock (PrivateWidgetPick); a
        // long press on it asks too, and adds it as a tap would once unlocked.
        onPickWidget = { info ->
            val pick = { leaveFor { host.pickWidget(info) } }
            if (!PrivateWidgetPick.guard(activity, info, pick)) pick()
        },
        onPickShortcut = { target -> leaveFor { host.pickShortcut(target) } },
        // Edit mode stays open while the finger rests; the drag itself (in
        // the activity) closes the sheet once the widget actually moves.
        onDragWidget = { info, preview ->
            PrivateWidgetPick.guard(activity, info) { leaveFor { host.pickWidget(info) } } ||
                host.dragWidget(info, preview)
        },
        onDragShortcut = { target, icon -> host.dragShortcut(target, icon) }
    )

    private val tabs = WidgetPickerTabs(binding.editWidgetTabs, binding.editWidgetSearch, adapter)

    init {
        binding.editWidgetRecycler.layoutManager = LinearLayoutManager(activity)
        binding.editWidgetRecycler.adapter = adapter
        binding.editWidgetRecycler.itemAnimator = null
        binding.editWidgetSearch.doAfterTextChanged { adapter.filter(it?.toString().orEmpty()) }
        adapter.onNoMatches = { none ->
            binding.editWidgetNoMatches.text = activity.getString(
                R.string.widget_search_no_matches, binding.editWidgetSearch.text.toString().trim()
            )
            binding.editWidgetNoMatches.isVisible = none
        }
        // Searching opens the sheet fully: part way up the keyboard covered
        // both the field and the list.
        binding.editWidgetSearch.setOnFocusChangeListener { _, focused ->
            if (focused && isOpen) behavior.settle(sheet, BottomSheetBehavior.STATE_EXPANDED, instant())
        }
        SpokenRole.outside(scrim)
        scrim.setOnClickListener { close() }
        behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                if (newState == BottomSheetBehavior.STATE_HIDDEN) closed()
                // Part way up again, the field is out of sight under the
                // keyboard: the keyboard goes.
                if (newState == BottomSheetBehavior.STATE_COLLAPSED) dropKeyboard()
            }

            // Below 0 it is on its way out of the window.
            override fun onSlide(bottomSheet: View, slideOffset: Float) {
                scrim.alpha = (1f + slideOffset).coerceIn(0f, 1f)
            }
        })
        // Nebula: left open through the screen going off, which locks the
        // private apps again (AppLock.relock), it comes back without them.
        activity.lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_START) adapter.leaveOutLocked(activity)
            }
        )
    }

    private fun instant() = !Animations.enabled(viewModel.state.value.prefs)

    // The sheet runs under the navigation bar; only its list pads out. The
    // window doesn't resize for the keyboard (adjustNothing), so the list
    // ends above it by itself.
    fun fit(bars: Insets, keyboard: Int) {
        topBar = bars.top
        binding.editWidgetRecycler.setPadding(0, 0, 0, sheet.dp(LIST_END_DP) + maxOf(bars.bottom, keyboard))
        fitHeight()
    }

    // Expanded, the sheet stops under the status bar rather than running its
    // handle up into it: a sheet opens to its own height, so it is the parent's
    // height less the bar. Not a top margin: the behaviour adds a margin to
    // the collapsed sheet when it lays it out but not when it settles after a
    // drag, so the sheet came back a status bar higher (#161).
    fun fitHeight() {
        val room = binding.root.height - topBar
        if (room <= 0) return
        // Part way up; all the way in a window too low to show a list there.
        val low = room < sheet.dp(LOW_WINDOW_DP)
        behavior.peekHeight = if (low) room else (binding.root.height * OPEN_SHARE).toInt()
        val params = sheet.layoutParams
        if (params.height != room) {
            params.height = room
            sheet.layoutParams = params
        }
    }

    fun open() {
        if (isOpen) return
        isOpen = true
        paint()
        fitHeight()
        binding.editWidgetSearch.setText("")
        PaneTitles.name(sheet, activity.getString(R.string.edit_widgets_shortcuts))
        scrim.alpha = if (instant()) 1f else 0f
        scrim.visibility = View.VISIBLE
        onTurned()
        // Nebula: the last list shows until the new one is ready (load), and
        // may be from while the private apps were unlocked.
        adapter.leaveOutLocked(activity)
        behavior.settle(sheet, BottomSheetBehavior.STATE_COLLAPSED, instant())
        load()
    }

    fun close(animate: Boolean = true) {
        dropKeyboard()
        if (behavior.state != BottomSheetBehavior.STATE_HIDDEN) {
            behavior.settle(sheet, BottomSheetBehavior.STATE_HIDDEN, !animate || instant())
        }
        closed(gone = !animate || instant())
    }

    // gone: false while it is still sliding out, and its scrim with it.
    private fun closed(gone: Boolean = true) {
        if (gone) scrim.visibility = View.GONE
        if (!isOpen) return
        isOpen = false
        dropKeyboard()
        // Named anew the next time, so a screen reader says it opened.
        sheet.accessibilityPaneTitle = null
        onTurned()
    }

    // The field would keep the window's focus on the home screen, and the
    // keyboard would come back with it on every return home.
    private fun dropKeyboard() {
        if (!binding.editWidgetSearch.hasFocus()) return
        activity.getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(binding.editWidgetSearch.windowToken, 0)
        binding.editWidgetSearch.clearFocus()
    }

    // The settings pages' colors (Nebula: PickerLook), light or dark with the
    // app; dark, the pages show through a little, with a light edge.
    private fun paint() {
        val look = PickerLook.of(activity, viewModel.state.value.prefs)
        adapter.look = look
        isLight = ColorUtils.calculateLuminance(look.page) > LIGHT_SURFACE
        (sheet.background?.mutate() as? GradientDrawable)?.apply {
            setColor(if (isLight) look.page else ColorUtils.setAlphaComponent(look.page, SEE_THROUGH))
            setStroke(sheet.dp(1), if (isLight) 0 else EDGE)
        }
        paintInk(WidgetPickerSheet.readableContext(activity, look.page), look)
        tabs.paint(look)
    }

    // The sheet's text and icons in the shade that reads on its color, as
    // the standalone picker's (#498). Rows made for another shade are made
    // again.
    private fun paintInk(ink: Context, look: PickerLook) {
        binding.editWidgetTitle.setTextColor(look.ink)
        look.search(binding.editWidgetSearch)
        binding.editWidgetNoMatches.setTextColor(look.muted)
        val uiMode = ink.resources.configuration.uiMode
        if (adapter.inflationContext?.resources?.configuration?.uiMode != uiMode) {
            adapter.inflationContext = ink
            val list = binding.editWidgetRecycler
            list.adapter = null
            list.recycledViewPool.clear()
            list.adapter = adapter
        }
    }

    private fun load() {
        activity.lifecycleScope.launch {
            val (cellWidth, cellHeight) = host.cellSizePx()
            val (cols, rows) = host.grid()
            val icons = WidgetPickerIcons.of(viewModel.appCatalog())
            // The launcher's own row heads the list and is all that shows
            // as the sheet rises, so the first time it goes in at once; the
            // apps follow. Later the last list stays until the new one is
            // ready: cut to one row, the sheet lost its place and came back
            // at the top every time.
            val own = withContext(Dispatchers.Default) {
                WidgetPickerGroups.launcherGroup(
                    activity, icons, WidgetPickerGroups.CellGrid(cellWidth, cellHeight, cols, rows)
                )
            }
            if (isOpen && adapter.isEmpty) adapter.submit(listOf(own), expandAll = false)
            val apps = withContext(Dispatchers.Default) {
                WidgetPickerGroups.build(activity, cellWidth, cellHeight, cols, rows, icons = icons)
            }
            if (isOpen) adapter.submit(listOf(own) + apps, expandAll = false)
        }
    }

    private companion object {
        const val OPEN_SHARE = 0.645f
        const val LOW_WINDOW_DP = 480
        const val LIST_END_DP = 24
        const val LIGHT_SURFACE = 0.5

        // 96% of the color, and white at 14% round its top.
        const val SEE_THROUGH = 0xF5
        const val EDGE = 0x24FFFFFF
    }
}

// Nebula: takes the private apps' rows out of the list as it stands, where
// they are locked by now (WidgetPickerGroups.withoutLocked).
private fun WidgetPickerAdapter.leaveOutLocked(context: Context) {
    val graph = context.appGraph
    val left = WidgetPickerGroups.withoutLocked(groups, graph.preferences.latest, graph.catalog.ownSerial)
    if (left.size < groups.size) submit(left, expandAll = false)
}

// The sheet settles on a scroller, which the system's animation scale
// doesn't reach. With animations off (instant) it is put where the state
// rests first, so the settle has nowhere to go and the state lands at once.
// A layout pending puts the sheet back where its old state rests and the
// behaviour settles after it, from a post: so the sheet is put in place
// again from a post queued just ahead of that one.
private fun BottomSheetBehavior<*>.settle(sheet: View, target: Int, instant: Boolean) {
    if (instant && sheet.isLaidOut) {
        placeSheet(sheet, target)
        sheet.post { if (state != target) placeSheet(sheet, target) }
    }
    state = target
}

private fun BottomSheetBehavior<*>.placeSheet(sheet: View, target: Int) {
    val parent = sheet.parent as? View ?: return
    val top = when (target) {
        BottomSheetBehavior.STATE_HIDDEN -> parent.height
        BottomSheetBehavior.STATE_COLLAPSED -> parent.height - peekHeight
        BottomSheetBehavior.STATE_EXPANDED -> expandedOffset
        else -> return
    }
    ViewCompat.offsetTopAndBottom(sheet, top - sheet.top)
}
