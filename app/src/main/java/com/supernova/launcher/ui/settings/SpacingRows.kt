package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.DockFrame
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.Spacing
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the bars for room in and around a surface (SurfaceSpacing): the
// dock's padding over and under its icons and its margins, and Search by
// index's gap. Always on their page; greyed where the
// dock's background leaves no edge to keep clear of.
class SpacingRows(private val context: Context, private val viewModel: LauncherViewModel) {

    // The icons' room.
    fun dockIcons(): List<SettingItem> = listOf(
        row(R.string.dock_padding_side, 0..SurfaceSpacing.MARGIN_MAX, DockSidePadding::of, DockSidePadding::with)
            .resettable(
                RowReset(DockSidePadding::differs) {
                    write(DockSidePadding.copied(from = it, onto = viewModel.state.value.prefs))
                }
            ),
        row(
            R.string.dock_padding_top, SurfaceSpacing.PADDING_MIN..SurfaceSpacing.PADDING_MAX,
            { it.dockPaddingV }, pinned(SurfaceSpacing::withDockTopPadding)
        ),
        row(
            R.string.dock_padding_bottom, SurfaceSpacing.PADDING_MIN..SurfaceSpacing.PADDING_MAX,
            SurfaceSpacing::dockBottomPadding, pinned(set(SurfaceId.DOCK) { dp -> copy(paddingBottom = dp) })
        )
    )

    // The dock's gap to the screen's bottom. barUnder: why it does nothing
    // while the search bar is under the dock, which then stands on the bar
    // whatever its background's edges (BottomChrome, DockShape.edges).
    fun dockBottomMargin(barUnder: (LauncherPrefs) -> Int?): SettingItem = row(
        R.string.margin_bottom, 0..SurfaceSpacing.MARGIN_MAX,
        SurfaceSpacing::dockBottomMargin, pinned(set(SurfaceId.DOCK) { dp -> copy(marginBottom = dp) })
    ).blockedWhen(barUnder).waitsOnFloatingDock(barUnder)

    // The background's own room, apart from the icons' (DockFrame): its gap
    // to the screen's sides, 0 for edge to edge, and how far it reaches over
    // and under the icons.
    fun dockBackground(): List<SettingItem> = listOf(
        row(
            R.string.dock_bg_margin_side, 0..DOCK_MARGIN_MAX, DockFrame::bgSide,
            pinned(set(SurfaceId.DOCK) { dp -> copy(bgMarginSide = dp) })
        ),
        row(
            R.string.dock_bg_padding_top, DockFrame.BG_PADDING_MIN..DockFrame.PADDING_MAX, DockFrame::bgTop,
            pinned(set(SurfaceId.DOCK) { dp -> copy(bgPaddingTop = dp) })
        ),
        row(
            R.string.dock_bg_padding_bottom, DockFrame.BG_PADDING_MIN..DockFrame.PADDING_MAX, DockFrame::bgBottom,
            pinned(set(SurfaceId.DOCK) { dp -> copy(bgPaddingBottom = dp) })
        )
    )

    // Search by index's gap between its letters; its margins are the
    // template's rows (SurfaceTemplate).
    fun indexGap(): SettingItem = row(
        R.string.index_gap, 0..INDEX_GAP_MAX,
        { SurfaceSpacing.index(it).gap }, set(SurfaceId.INDEX) { dp -> copy(gap = dp) }
    )

    // A background that runs to the screen's edges rests on the navigation
    // bar, or runs under it, so nothing is under it to keep clear of.
    private fun SettingItem.waitsOnFloatingDock(barUnder: (LauncherPrefs) -> Int?): SettingItem {
        fun free(prefs: LauncherPrefs) = prefs.dockBgStyle != DockBgStyle.NONE && barUnder(prefs) == null
        return waitsOn(R.string.dock_bg_margin_side) { free(it) && DockFrame.bgSide(it) == 0 }
            .waitsOn(R.string.dock_bg_behind_nav) { free(it) && it.dockBgBehindNav }
    }

    // Each dock bar first writes down what the background and icons show
    // (DockFrame.pin), so moving one leaves the other where it is.
    private fun pinned(with: (LauncherPrefs, Int) -> LauncherPrefs): (LauncherPrefs, Int) -> LauncherPrefs =
        { prefs, dp -> with(DockFrame.pin(prefs), dp) }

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
        display: (Int) -> String = ::inDp
    ): SettingItem = SettingItem.Slider(
        title, min = range.first, max = range.last,
        get = get,
        set = { dp -> write(with(viewModel.state.value.prefs, dp)) },
        display = display,
        preview = with
    )

    private fun write(next: LauncherPrefs) = viewModel.setAll(
        listOf(
            PrefWrite(Pref.styleConfig, next.styleConfig),
            PrefWrite(Pref.dockPaddingH, next.dockPaddingH),
            PrefWrite(Pref.dockPaddingV, next.dockPaddingV),
            PrefWrite(Pref.dockMargin, next.dockMargin)
        )
    )

    private companion object {
        // Wide enough for a dock no wider than its icons: five 48dp icons
        // leave a phone's dock some 65dp at each side. The icons shrink to
        // fit a slot narrower than they are (dockIconBoxPx).
        const val DOCK_MARGIN_MAX = SurfaceSpacing.MARGIN_MAX
        const val INDEX_GAP_MAX = 48
    }
}

// Nebula: how Search by index's panel uses its room (SurfaceSpacing).
fun LauncherViewModel.editIndexRoom(change: (Spacing) -> Spacing) =
    set(Pref.styleConfig, SurfaceSpacing.with(state.value.prefs, SurfaceId.INDEX, change).styleConfig)
