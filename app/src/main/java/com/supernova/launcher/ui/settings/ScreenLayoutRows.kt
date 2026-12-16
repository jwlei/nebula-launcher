package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.GridLimits
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.ScreenGrid
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenSettings
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: Labs' rows for the screens with a home screen of their own
// (ScreenLayouts): a switch per screen and, under it while it is on, that
// screen's grid and dock and a way to start it again from the main one.
class ScreenLayoutRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    // Asks first: it replaces what the screen holds.
    private val restart: (ScreenKind) -> Unit
) {

    // Each row's own title: the settings search tells rows apart by it.
    private class Titles(
        @StringRes val use: Int,
        @StringRes val summary: Int,
        @StringRes val columns: Int,
        @StringRes val rows: Int,
        @StringRes val dock: Int,
        @StringRes val restart: Int
    )

    fun labs(): List<SettingItem> = listOf(SettingItem.Header(R.string.screen_layouts)) +
        screen(
            ScreenKind.WIDE,
            Titles(
                R.string.screen_wide_use, R.string.screen_wide_summary, R.string.screen_wide_columns,
                R.string.screen_wide_rows, R.string.screen_wide_dock, R.string.screen_wide_restart
            )
        ) +
        screen(
            ScreenKind.LANDSCAPE,
            Titles(
                R.string.screen_landscape_use, R.string.screen_landscape_summary, R.string.screen_landscape_columns,
                R.string.screen_landscape_rows, R.string.screen_landscape_dock, R.string.screen_landscape_restart
            )
        )

    private fun screen(kind: ScreenKind, titles: Titles): List<SettingItem> {
        val on: (LauncherPrefs) -> Boolean = { ScreenSettings.of(it).has(kind) }
        fun grid(prefs: LauncherPrefs): ScreenGrid = ScreenSettings.of(prefs).gridOf(kind)
        fun bar(
            title: Int, most: Int, mostBig: Int, least: Int,
            get: (LauncherPrefs) -> Int, with: ScreenGrid.(Int) -> ScreenGrid
        ) = SettingItem.Slider(
            title,
            min = least, max = most, bigGridMax = mostBig,
            get = get,
            set = { value -> viewModel.editScreens { withGrid(kind, gridOf(kind).with(value)) } },
            display = { it.toString() },
            visibleIf = on
        ).nested()
        return listOf(
            SettingItem.Toggle(
                titles.use,
                get = on,
                set = { use -> viewModel.editScreens { with(kind, use) } },
                subtitle = titles.summary
            ),
            bar(
                titles.columns, GridLimits.DESKTOP, GridLimits.DESKTOP_BIG, GRID_MIN,
                { grid(it).cols ?: it.gridCols }
            ) { copy(cols = it) },
            bar(
                titles.rows, GridLimits.DESKTOP, GridLimits.DESKTOP_BIG, GRID_MIN,
                { grid(it).rows ?: it.gridRows }
            ) { copy(rows = it) },
            bar(
                titles.dock, GridLimits.DOCK, GridLimits.DOCK_BIG, DOCK_MIN,
                { grid(it).dock ?: it.dockCount }
            ) { copy(dock = it) },
            SettingItem.Row(
                titles.restart,
                subtitle = { context.getString(R.string.screen_restart_summary) },
                onClick = { restart(kind) },
                visibleIf = on,
                look = SettingItem.RowLook(end = 0)
            ).nested()
        )
    }

    private companion object {
        // As the Home screen's grid dialog and the Dock's own bar.
        const val GRID_MIN = 2
        const val DOCK_MIN = 3
    }
}
