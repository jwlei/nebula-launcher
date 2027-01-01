package com.jwlei.nebula.ui.settings

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.GridLimits
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.modes.ScreenGrid
import com.jwlei.nebula.modes.ScreenKind
import com.jwlei.nebula.modes.ScreenSettings
import com.jwlei.nebula.ui.HomeOrientation
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: Labs' rows for the screens with a home screen of their own
// (ScreenLayouts): a switch per screen and, under it while it is on, that
// screen's grid and dock and a way to copy the main one to it again.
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
        ).also(::whereWide) +
        screen(
            ScreenKind.LANDSCAPE,
            Titles(
                R.string.screen_landscape_use, R.string.screen_landscape_summary, R.string.screen_landscape_columns,
                R.string.screen_landscape_rows, R.string.screen_landscape_dock, R.string.screen_landscape_restart
            )
        ).also(::whileTurning)

    // The unfolded screen's switch on a phone that has no such screen: greyed,
    // and says so. A foldable is told by its hinge; one that reports none has
    // the switch once it is unfolded.
    private fun whereWide(rows: List<SettingItem>) {
        rows.first().blockedWhen { prefs ->
            val on = ScreenSettings.of(prefs).has(ScreenKind.WIDE)
            R.string.needs_wide_screen.takeIf { neverWide(DeviceProfile.isWide(context), hinged, on) }
        }
    }

    private val hinged: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)
    }

    // The landscape rows while the home screen never turns, as on a phone by
    // default: the switch is greyed and says why, and the rows under it are
    // away, which the settings search says too.
    private fun whileTurning(rows: List<SettingItem>) {
        rows.first().blockedWhen { prefs -> R.string.needs_screen_rotation.takeIf { _ -> upright(prefs) } }
        rows.drop(1).forEach { row ->
            row.hiddenWhen { prefs ->
                SettingItem.HiddenBy(
                    R.string.home_orientation, SettingItem.HiddenBy.Needs.OTHER, R.string.settings_section_home
                ).takeIf { upright(prefs) }
            }
        }
    }

    private fun upright(prefs: LauncherPrefs): Boolean = staysUpright(
        HomeOrientation.fromPrefs(prefs), wide = DeviceProfile.isWide(context),
        systemTurns = Build.VERSION.SDK_INT >= ANDROID_16
    )

    private fun screen(kind: ScreenKind, titles: Titles): List<SettingItem> {
        val on: (LauncherPrefs) -> Boolean = { ScreenSettings.of(it).has(kind) }
        fun grid(prefs: LauncherPrefs): ScreenGrid = ScreenSettings.of(prefs).gridOf(kind)
        // Hidden by the screen's switch rather than ruled out, so the
        // settings search still finds the row and leads to that switch.
        fun SettingItem.whileOn() = hiddenWhen { needsOn(titles.use, !on(it)) }
        fun bar(
            title: Int, most: Int, mostBig: Int, least: Int,
            get: (LauncherPrefs) -> Int, with: ScreenGrid.(Int) -> ScreenGrid
        ): SettingItem {
            val set: (Int) -> Unit = { value -> viewModel.editScreens { withGrid(kind, gridOf(kind).with(value)) } }
            return SettingItem.Slider(
                title,
                min = least, max = most, bigGridMax = mostBig,
                get = get,
                set = set,
                display = { it.toString() }
            ).resettable(
                // A screen that is off has nothing changed and nothing to reset.
                RowReset({ a, b -> on(a) && get(a) != get(b) }) { set(get(it)) }
            ).whileOn().nested()
        }
        // By the screen the rows are for: the unfolded one's dock can be set
        // with the phone folded.
        val wide = kind == ScreenKind.WIDE || DeviceProfile.isWide(context)
        return listOf(
            SettingItem.Toggle(
                titles.use,
                get = on,
                set = { use -> viewModel.editScreens { with(kind, use) } },
                subtitle = titles.summary
            ),
            bar(
                titles.columns, GridLimits.desktop(wide), GridLimits.DESKTOP_BIG, GRID_MIN,
                { grid(it).cols ?: it.home.gridCols }
            ) { copy(cols = it) },
            bar(
                titles.rows, GridLimits.desktop(wide), GridLimits.DESKTOP_BIG, GRID_MIN,
                { grid(it).rows ?: it.home.gridRows }
            ) { copy(rows = it) },
            bar(
                titles.dock, GridLimits.dock(wide), GridLimits.dockBig(wide), DOCK_MIN,
                { grid(it).dock ?: it.dock.dockCount }
            ) { copy(dock = it) },
            SettingItem.Row(
                titles.restart,
                subtitle = { context.getString(R.string.screen_restart_summary) },
                onClick = { restart(kind) },
                look = SettingItem.RowLook(end = 0)
            ).whileOn().nested()
        )
    }

    companion object {
        // Whether the home screen is never held sideways (as
        // LauncherActivity.homeOrientationRequest asks for it). systemTurns:
        // from Android 16 a wide screen turns with the phone whatever an app
        // asks for.
        internal fun staysUpright(orientation: HomeOrientation, wide: Boolean, systemTurns: Boolean): Boolean =
            when (orientation) {
                HomeOrientation.DEFAULT -> !wide
                HomeOrientation.PORTRAIT -> !(wide && systemTurns)
                HomeOrientation.AUTO_ROTATE, HomeOrientation.LANDSCAPE -> false
            }

        // Whether a home screen for the unfolded screen would never show. One
        // that is on can always be turned off (a backup from a foldable).
        internal fun neverWide(wide: Boolean, hinged: Boolean, on: Boolean): Boolean = !wide && !hinged && !on

        private const val ANDROID_16 = 36

        // As the Home screen's grid dialog and the Dock's own bar.
        private const val GRID_MIN = 2
        private const val DOCK_MIN = 3
    }
}
