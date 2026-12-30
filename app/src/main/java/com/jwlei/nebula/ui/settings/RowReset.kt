package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.onboarding.OnboardingChoices
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.SearchBarConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

// Nebula: how one settings row goes back to a value. differs says whether
// the row reads differently in two snapshots; apply writes the row's value
// from one: the defaults reset the row, the prefs from before a reset undo it.
// default is the first of these for this row: a fresh install's, but for a
// row of a surface's own style the theme's (ThemeDefaults).
class RowReset(
    val differs: (LauncherPrefs, LauncherPrefs) -> Boolean,
    val default: (now: LauncherPrefs, fresh: LauncherPrefs) -> LauncherPrefs = { _, fresh -> fresh },
    val apply: (LauncherPrefs) -> Unit
) {
    // For a row that has a value of its own only while its page does (own),
    // as under Custom labels. Until then it reads what it inherits, which is
    // no change to this page: written back by an Undo, it would be one.
    fun whileOwn(own: (LauncherPrefs) -> Boolean): RowReset =
        RowReset({ a, b -> (own(a) || own(b)) && differs(a, b) }, default, apply)

    companion object {
        // For a row of one value: the one it reads, written as its tap does.
        fun <T> of(current: (LauncherPrefs) -> T, set: (T) -> Unit): RowReset =
            RowReset({ a, b -> current(a) != current(b) }) { set(current(it)) }

        // What a fresh install on this screen starts with, as Backup's
        // Reset to default writes it (LauncherViewModel.resetToDefaults).
        fun defaults(context: Context): LauncherPrefs = fresh(DeviceProfile.forDevice(context.applicationContext))

        // The screen's grid and the default search bar, with the first run's
        // start over them (OnboardingChoices.start): the Nebula preset and
        // Roomy. With no wallpaper to read, its colours are the wallpaper's
        // and the accent the start's own.
        fun fresh(profile: DeviceProfile): LauncherPrefs {
            val plain = profile.applyTo(LauncherPrefs()).withSearch {
                copy(searchBarConfig = SearchBarConfig(desktop = DesktopSearchBarConfig.FRESH).encode())
            }
            return LauncherPreferences.applied(plain, OnboardingChoices.start(plain, null, emptyMap(), profile))
        }

        // The rows of a page that read differently from target, in page
        // order. A row no setting can bring back (visibleIf) is left alone.
        fun pending(rows: List<SettingItem>, now: LauncherPrefs, target: LauncherPrefs): List<SettingItem> =
            rows.filter { row -> row.visibleIf(now) && row.reset?.differs?.invoke(now, target) == true }

        // The rows that aren't at their own default.
        fun changed(rows: List<SettingItem>, now: LauncherPrefs, fresh: LauncherPrefs): List<SettingItem> =
            rows.filter { pending(listOf(it), now, defaultOf(it, now, fresh)).isNotEmpty() }

        // Whether the row is a change to list: it does something now, isn't at
        // its default, and isn't only where the choice over it put it.
        fun stands(row: SettingItem, now: LauncherPrefs, fresh: LauncherPrefs): Boolean {
            val followed = row.movedBy?.invoke(now, fresh)
            return row.worksIn(now) && changed(listOf(row), now, fresh).isNotEmpty() &&
                (followed == null || pending(listOf(row), now, followed).isNotEmpty())
        }

        fun defaultOf(row: SettingItem, now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
            row.reset?.default?.invoke(now, fresh) ?: fresh

        // Each row to its own default, read as it comes to it: a page's
        // first row may put the surface back on the theme.
        suspend fun toDefaults(
            rows: List<SettingItem>,
            fresh: LauncherPrefs,
            prefs: () -> LauncherPrefs,
            updates: Flow<LauncherPrefs>
        ): Int = rows.sumOf { run(listOf(it), defaultOf(it, prefs(), fresh), prefs, updates) }

        // The row's value in snapshot, as the row would show it: its menu's
        // "Reset to default: 5".
        fun label(context: Context, row: SettingItem, snapshot: LauncherPrefs): CharSequence? = when (row) {
            is SettingItem.Toggle -> context.getString(if (row.get(snapshot)) R.string.mode_on else R.string.mode_off)
            is SettingItem.Slider -> row.display(row.get(snapshot))
            is SettingItem.Row -> row.subtitle(snapshot)
            is MenuItemRow -> row.summary(context, snapshot)
            else -> null
        }

        // Writes the rows back to target one at a time, each after the
        // last one's write has come back. Many rows edit one stored value
        // (a search bar's JSON), so of two writes in a row the second would
        // start from the old value and undo the first.
        suspend fun run(
            rows: List<SettingItem>,
            target: LauncherPrefs,
            prefs: () -> LauncherPrefs,
            updates: Flow<LauncherPrefs>
        ): Int {
            var changed = 0
            for (row in rows) {
                val now = prefs()
                if (pending(listOf(row), now, target).isEmpty()) continue
                row.reset?.apply?.invoke(target)
                changed++
                withTimeoutOrNull(WRITE_WAIT_MS) { updates.first { it != now } }
            }
            return changed
        }

        private const val WRITE_WAIT_MS = 1500L
    }
}
