package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.DockRowStack
import com.jwlei.nebula.ui.DockWidth
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.Spacing
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the bars for room in and around a surface (SurfaceSpacing): the
// dock's padding and margins, and Search by index's gap.
class SpacingRows(private val context: Context, private val viewModel: LauncherViewModel) {

    fun dockIcons(): List<SettingItem> = listOf(
        // In from the background's sides, which the dock's Width sets.
        row(R.string.dock_padding_side, 0..SurfaceSpacing.MARGIN_MAX, DockWidth::inset, DockWidth::withInset),
        BarSizeRows.followsDock(topPadding()),
        BarSizeRows.followsDock(bottomPadding())
    )

    // Between the dock's rows, those that always show and the expanded dock's
    // alike: right under Dock rows (DockGridRows), and not among Expandable
    // dock's own, which are gone for a dock of two rows that doesn't fold.
    fun dockRowGap(): SettingItem = row(
        R.string.dock_row_gap, 0..SurfaceSpacing.PADDING_MAX,
        DockRowStack::gapDp, set(SurfaceId.DOCK) { dp -> copy(gap = dp) }
    ).hiddenWhen { dependsOn(R.string.dock_rows, DockRows.rows(it) <= 1) }

    // The room over the icons and under them, the background's reach with it.
    private fun topPadding(): SettingItem = row(
        R.string.dock_padding_top, DockFrame.PADDING_MIN..SurfaceSpacing.PADDING_MAX,
        { it.dock.dockPaddingV }, SurfaceSpacing::withDockTopPadding
    )

    private fun bottomPadding(): SettingItem = row(
        R.string.dock_padding_bottom, DockFrame.PADDING_MIN..SurfaceSpacing.PADDING_MAX,
        SurfaceSpacing::dockBottomPadding, set(SurfaceId.DOCK) { dp -> copy(paddingBottom = dp) }
    )

    // The dock's gap to the navigation bar: Space below dock, on the Home
    // screen page, which shows it while the dock is the lowest thing and its
    // background leaves an edge to keep clear (HomeChromeRows).
    fun dockBottomMargin(): SettingItem = row(
        R.string.home_room_below_dock, 0..SurfaceSpacing.MARGIN_MAX,
        SurfaceSpacing::dockBottomMargin, set(SurfaceId.DOCK) { dp -> copy(marginBottom = dp) },
        measure = Measure.BOTTOM_EDGE
    )

    // Search by index's gap between its letters; its margins are the
    // template's rows (SurfaceTemplate).
    fun indexGap(): SettingItem = row(
        R.string.index_gap, 0..INDEX_GAP_MAX,
        { SurfaceSpacing.index(it).gap }, set(SurfaceId.INDEX) { dp -> copy(gap = dp) }
    )

    private fun set(surface: SurfaceId, change: Spacing.(Int) -> Spacing): (LauncherPrefs, Int) -> LauncherPrefs =
        { prefs, dp -> SurfaceSpacing.with(prefs, surface) { it.change(dp) } }

    private fun inDp(dp: Int): String = context.getString(R.string.padding_dp_value, dp)

    // with: prefs with the bar's value in them, for its preview and, written
    // back whole, the setting: one bar may move two values.
    private fun row(
        @StringRes title: Int,
        range: IntRange,
        get: (LauncherPrefs) -> Int,
        with: (LauncherPrefs, Int) -> LauncherPrefs,
        measure: Measure? = null
    ): SettingItem = SettingItem.Slider(
        title, min = range.first, max = range.last,
        get = get,
        set = { dp -> viewModel.setDockRoom(with(viewModel.state.value.prefs, dp)) },
        display = ::inDp,
        preview = with,
        measure = measure
    )

    private companion object {
        const val INDEX_GAP_MAX = 48
    }
}

// Nebula: all that the dock's room is kept in, written at once: one bar may
// move several of them.
internal fun LauncherViewModel.setDockRoom(next: LauncherPrefs) = setAll(
    listOf(
        PrefWrite(Pref.styleConfig, next.colors.styleConfig),
        PrefWrite(Pref.dockPaddingH, next.dock.dockPaddingH),
        PrefWrite(Pref.dockPaddingV, next.dock.dockPaddingV),
        PrefWrite(Pref.dockMargin, next.dock.dockMargin)
    )
)

// Nebula: how Search by index's panel uses its room (SurfaceSpacing).
fun LauncherViewModel.editIndexRoom(change: (Spacing) -> Spacing) =
    set(Pref.styleConfig, SurfaceSpacing.with(state.value.prefs, SurfaceId.INDEX, change).colors.styleConfig)
