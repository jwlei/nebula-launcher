package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.BarWidth
import com.jwlei.nebula.ui.DockContent
import com.jwlei.nebula.ui.DockHeight
import com.jwlei.nebula.ui.DockWidth
import com.jwlei.nebula.ui.DrawerBarRoom
import com.jwlei.nebula.ui.DrawerDockHeight
import com.jwlei.nebula.ui.DrawerDockWidth
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.SearchBarHeight
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.editSearchBars
import com.jwlei.nebula.ui.place
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.math.roundToInt

// Nebula: Width and Height, the two rows both search bars and both docks have
// first in their page's Layout. Neither is a value of its own: Width is the
// bar's side margin in percent of the screen (BarWidth), and a dock's Height
// the room over and under its icons (DockHeight), so nothing moves until a
// slider does. A search bar's Height is stored as one (SearchBarRooms).
internal class BarSizeRows(private val context: Context, private val viewModel: LauncherViewModel) {

    private val now: LauncherPrefs get() = viewModel.state.value.prefs
    private val screen: Int get() = BarWidth.screenDp(context)

    // Placed freely the bar is as wide as its place on the page.
    val homeBarWidth: SettingItem = width(
        Margin(
            bar = { BarWidth.homeBar(it, screen) },
            side = { SurfaceSpacing.barSide(it, screen) },
            unset = SurfaceSpacing.BAR_SIDE,
            with = BarWidth.Companion::withHomeSide
        ),
        write = ::writeStyle
    ).searchableBy(R.string.surface_margin_side).hiddenWhen {
        dependsOn(R.string.search_bar_place, SearchBarPrefs.desktopBar(it).place == SearchBarPlacement.WIDGET)
    }

    // The whole row, with the buttons beside the bar.
    val drawerBarWidth: SettingItem = width(
        Margin(
            bar = { BarWidth.drawerBar(it, screen) },
            side = { DrawerBarRoom.side(SearchBarPrefs.drawerBar(it)) },
            unset = DrawerBarRoom.SIDE_DP,
            with = { p, side -> SearchBarPrefs.withDrawerBar(p) { DrawerBarRoom.withSide(it, side) } }
        ),
        write = { next ->
            val side = SearchBarPrefs.drawerBar(next).sideMargin
            viewModel.editSearchBars { copy(drawer = drawer.copy(sideMargin = side)) }
        }
    ).searchableBy(R.string.surface_margin_side)

    val dockWidth: SettingItem = width(
        Margin(
            bar = { DockWidth.of(it, screen, context.resources.displayMetrics.density) },
            side = DockWidth::side, with = DockWidth::with
        ),
        write = viewModel::setDockRoom
    ).searchableBy(R.string.was_dock_bg_margin_side)

    val dockHeight: SettingItem = height(
        range = DockHeight::range, get = DockHeight::room, with = DockHeight::with,
        tall = { DockContent.homePx(context, it) }, both = { DockHeight.top(it) + DockHeight.bottom(it) },
        write = viewModel::setDockRoom
    ).resettable(RowReset.of(DockHeight::extra) { viewModel.setDockRoom(DockHeight.withExtra(now, it)) })

    // Reset by its own margin: the drawer's side padding moves it too.
    val drawerDockWidth: SettingItem = width(
        Margin(
            bar = { DrawerDockWidth.of(context, it) }, side = DrawerDockWidth::side,
            least = DrawerDockWidth::leastSide, with = DrawerDockWidth::with
        ),
        write = ::writeStyle
    ).resettable(
        RowReset.of({ DrawerDockSpacing.room(it).marginSide }) { margin ->
            writeStyle(SurfaceSpacing.with(now, SurfaceId.DRAWER_DOCK) { it.copy(marginSide = margin) })
        }
    ).searchableBy(R.string.surface_margin_side)

    val drawerDockHeight: SettingItem = height(
        range = DrawerDockHeight::range,
        get = DrawerDockHeight::room, with = DrawerDockHeight::with,
        tall = { DockContent.drawerPx(context, it) }, both = DrawerDockHeight::both,
        write = ::writeStyle
    )

    private fun writeStyle(next: LauncherPrefs) = viewModel.set(Pref.styleConfig, next.colors.styleConfig)

    // A bar's side margin: its value in dp, where it is unset, the least it
    // goes to, and the prefs with another.
    private class Margin(
        val bar: (LauncherPrefs) -> BarWidth,
        val side: (LauncherPrefs) -> Int,
        val unset: Int = 0,
        val least: (LauncherPrefs) -> Int = { 0 },
        val with: (LauncherPrefs, Int) -> LauncherPrefs
    ) {
        fun percent(prefs: LauncherPrefs): Int = bar(prefs).let { it.percent(it.drawn(side(prefs))) }

        fun moved(prefs: LauncherPrefs, percent: Int): LauncherPrefs {
            val bar = bar(prefs)
            val drawn = bar.drawn(side(prefs))
            val side = bar.side(percent, now = drawn, unset = unset)
            return if (side == drawn) prefs else with(prefs, side)
        }
    }

    // Reset by the margin stored: two of them can read the same percent.
    private fun width(margin: Margin, write: (LauncherPrefs) -> Unit): SettingItem.Slider = SettingItem.Slider(
        R.string.bar_width, min = 0, max = BarWidth.FULL,
        get = margin::percent,
        set = { write(margin.moved(now, it)) },
        display = { context.getString(R.string.opacity_percent, it) },
        preview = margin::moved,
        measure = Measure.BAR_WIDTH
    ).apply {
        minBy = { margin.bar(it).leastPercent }
        maxBy = { margin.bar(it).percent(margin.least(it)) }
        resettable(RowReset.of(margin.side) { write(margin.with(now, it)) })
        searchableBy(R.string.bar_width_keywords)
    }

    // A dock's: the slider holds the room at each end, and reads the height
    // that makes. tall: what the dock holds, in px; both: both ends' room.
    @Suppress("LongParameterList")
    private fun height(
        range: (LauncherPrefs) -> IntRange,
        get: (LauncherPrefs) -> Int,
        with: (LauncherPrefs, Int) -> LauncherPrefs,
        tall: (LauncherPrefs) -> Int,
        both: (LauncherPrefs) -> Int,
        write: (LauncherPrefs) -> Unit
    ): SettingItem.Slider {
        val held = Held(tall)
        return SettingItem.Slider(
            R.string.search_bar_height, min = 0, max = SurfaceSpacing.PADDING_MAX,
            get = get,
            set = { write(with(now, it)) },
            display = { room -> inDp(now.let { held.dp(it) + both(it) + 2 * (room - get(it)) }) },
            preview = with,
            measure = Measure.BAR_HEIGHT
        ).apply {
            minBy = { leastRoom(range(it).first, get(it), held.dp(it) + both(it)) }
            maxBy = { range(it).last }
            searchableBy(R.string.dock_height_keywords)
        }
    }

    private fun inDp(dp: Int): String = context.getString(R.string.padding_dp_value, dp)

    // What a dock holds, measured once for the prefs as they are: the number
    // is asked for at every step.
    private inner class Held(private val tall: (LauncherPrefs) -> Int) {
        private var last: Pair<LauncherPrefs, Int>? = null

        fun dp(prefs: LauncherPrefs): Int = last?.takeIf { it.first == prefs }?.second
            ?: (tall(prefs) / context.resources.displayMetrics.density).roundToInt().also { last = prefs to it }
    }

    internal companion object {
        // The least room a dock's slider goes to: no thinner a bar than a
        // search bar can be, however small its icons, unless it is already.
        // room: at each end now, with the dock heightDp tall.
        fun leastRoom(least: Int, room: Int, heightDp: Int): Int =
            maxOf(least, minOf(room, room - (heightDp - SearchBarHeight.MIN_DP).floorDiv(2)))

        // For a dock's own padding rows: what Height alone made of them, which
        // is no change of theirs (SettingItem.movedBy).
        fun followsDock(row: SettingItem): SettingItem = row.apply {
            movedBy = { now, fresh -> DockHeight.withExtra(fresh, DockHeight.extra(now)) }
        }

        fun followsDrawerDock(row: SettingItem): SettingItem = row.apply {
            movedBy = { now, fresh -> DrawerDockHeight.with(fresh, DrawerDockHeight.room(now)) }
        }

        // The Layout group of a page that has only these.
        fun group(width: SettingItem, height: SettingItem): List<SettingItem> =
            listOf(SettingItem.Header(R.string.group_layout), width, height)
    }
}
