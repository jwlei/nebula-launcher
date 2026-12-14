package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.DockPill
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.Spacing
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the bars for room in and around a surface (SurfaceSpacing): the
// dock's padding over and under its icons and its margins, Search by index's
// and the home screen's search bar's. Always on their page; greyed where the
// dock's background leaves no edge to keep clear of.
class SpacingRows(private val context: Context, private val viewModel: LauncherViewModel) {

    fun dock(): List<SettingItem> = listOf(
        row(
            R.string.dock_padding_top, SurfaceSpacing.PADDING_MIN..SurfaceSpacing.PADDING_MAX,
            { it.dockPaddingV }, SurfaceSpacing::withDockTopPadding
        ),
        row(
            R.string.dock_padding_bottom, SurfaceSpacing.PADDING_MIN..SurfaceSpacing.PADDING_MAX,
            SurfaceSpacing::dockBottomPadding, set(SurfaceId.DOCK) { dp -> copy(paddingBottom = dp) }
        ),
        row(
            R.string.margin_side, 0..DOCK_MARGIN_MAX, { it.dockMargin }, SurfaceSpacing::withDockSideMargin
        ).waitsOnFloatingDock().waitsOn(R.string.dock_bg_style) { it.dockBgStyle == DockBgStyle.NONE },
        row(
            R.string.margin_bottom, 0..SurfaceSpacing.MARGIN_MAX,
            SurfaceSpacing::dockBottomMargin, set(SurfaceId.DOCK) { dp -> copy(marginBottom = dp) }
        ).waitsOnFloatingDock()
    )

    // The pill's corners, in place of the Background radius while it is on.
    fun dockPill(): SettingItem = row(
        R.string.dock_pill_radius, 0..DockPill.FULL_DP, DockPill::ownRadiusDp, DockPill::withRadius
    ) { dp -> if (dp == DockPill.FULL_DP) context.getString(R.string.dock_pill_full) else inDp(dp) }

    fun index(): List<SettingItem> = listOf(
        row(
            R.string.index_gap, 0..INDEX_GAP_MAX,
            { SurfaceSpacing.index(it).gap }, set(SurfaceId.INDEX) { dp -> copy(gap = dp) }
        ),
        row(
            R.string.margin_side, 0..SurfaceSpacing.MARGIN_MAX,
            { SurfaceSpacing.index(it).side }, set(SurfaceId.INDEX) { dp -> copy(marginSide = dp) }
        ),
        row(
            R.string.margin_bottom, 0..SurfaceSpacing.MARGIN_MAX,
            { SurfaceSpacing.index(it).foot }, set(SurfaceId.INDEX) { dp -> copy(marginBottom = dp) }
        )
    )

    fun homeBar(): SettingItem = row(
        R.string.margin_side, 0..SurfaceSpacing.MARGIN_MAX,
        SurfaceSpacing::barSide, set(SurfaceId.SEARCH_BAR) { dp -> copy(marginSide = dp) }
    )

    // A background that runs to the screen's edges has no margin there.
    private fun SettingItem.waitsOnFloatingDock(): SettingItem =
        waitsOn(R.string.dock_bg_padding) { it.dockBgStyle != DockBgStyle.NONE && !it.dockBgPadding }
            .waitsOn(R.string.dock_bg_behind_nav) { it.dockBgStyle != DockBgStyle.NONE && it.dockBgBehindNav }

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
        set = { dp ->
            val next = with(viewModel.state.value.prefs, dp)
            viewModel.setAll(
                listOf(
                    PrefWrite(Pref.styleConfig, next.styleConfig),
                    PrefWrite(Pref.dockPaddingV, next.dockPaddingV),
                    PrefWrite(Pref.dockMargin, next.dockMargin)
                )
            )
        },
        display = display,
        preview = with
    )

    private companion object {
        const val DOCK_MARGIN_MAX = 48
        const val INDEX_GAP_MAX = 48
    }
}

// Nebula: how Search by index's panel uses its room (SurfaceSpacing).
fun LauncherViewModel.editIndexRoom(change: (Spacing) -> Spacing) =
    set(Pref.styleConfig, SurfaceSpacing.with(state.value.prefs, SurfaceId.INDEX, change).styleConfig)
