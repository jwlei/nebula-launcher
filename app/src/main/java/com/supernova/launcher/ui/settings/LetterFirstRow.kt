package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.LetterGroups

// Nebula: Rows that follow the sort order: how many rows of a letter's apps go by the order
// set for them (LetterGroups), All as the bar's last step. put: the prefs with
// that many, for the preview while the bar is dragged; save: writes it.
internal fun letterFirstRow(
    text: (Int) -> String,
    get: (LauncherPrefs) -> Int,
    put: (LauncherPrefs, Int) -> LauncherPrefs,
    save: (Int) -> Unit
): SettingItem = SettingItem.Slider(
    R.string.letter_first,
    min = LetterFirstSteps.range.first,
    max = LetterFirstSteps.range.last,
    get = { LetterFirstSteps.toStep(get(it)) },
    set = { step -> save(LetterFirstSteps.toFirst(step)) },
    display = { step ->
        val first = LetterFirstSteps.toFirst(step)
        if (first == LetterGroups.ALL) text(R.string.letter_first_all) else first.toString()
    },
    preview = { prefs, step -> put(prefs, LetterFirstSteps.toFirst(step)) },
    note = { text(R.string.letter_first_note) }
)

// Line after the first rows (RestLine).
internal fun letterLineRow(get: (LauncherPrefs) -> Boolean, save: (Boolean) -> Unit): SettingItem =
    SettingItem.Toggle(R.string.letter_line, get = get, set = save, subtitle = R.string.letter_line_summary)

// Under Sort within each letter, while that is an order by use or date.
internal fun SettingItem.whileRanked(sort: (LauncherPrefs) -> DrawerSort): SettingItem =
    hiddenWhen { unranked(sort(it)) }.nested()

// And under Rows that follow the sort order, while there is a rest for the line to be over.
internal fun SettingItem.whileSomeFirst(
    sort: (LauncherPrefs) -> DrawerSort,
    first: (LauncherPrefs) -> Int
): SettingItem = hiddenWhen { prefs ->
    unranked(sort(prefs)) ?: SettingItem.HiddenBy(R.string.letter_first, SettingItem.HiddenBy.Needs.OTHER)
        .takeIf { first(prefs) == LetterGroups.ALL }
}.nested()

private fun unranked(sort: DrawerSort): SettingItem.HiddenBy? =
    SettingItem.HiddenBy(R.string.letter_sort, SettingItem.HiddenBy.Needs.OTHER).takeIf { !sort.ranks }
