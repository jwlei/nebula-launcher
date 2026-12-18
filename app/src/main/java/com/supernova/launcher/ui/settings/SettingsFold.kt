package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.data.LauncherPrefs

// Nebula (I1): a fold, such as "Padding & margins": one row with a short
// summary of what it holds, whose rows sit nested under it and open and
// close with a tap on it, as a switch's nested rows do (SettingsAdapter's
// nests). So it ends where its rows end and swallows nothing after them,
// a search for one of its rows opens it on the way, its open state is
// remembered with the page's other folds (OpenFolds), and the page's
// reset still covers its rows, which stay the page's own.
internal object SettingsFold {

    fun of(
        @StringRes title: Int,
        summary: (LauncherPrefs) -> CharSequence?,
        rows: List<SettingItem>,
        visibleIf: (LauncherPrefs) -> Boolean = { true }
    ): List<SettingItem> =
        listOf(head(title, visibleIf, summary)) + rows.map { it.nested(it.nestLevel + 1) }

    // A fold of switches, its summary the names of those on ("Date,
    // Settings"), or Off.
    fun ofSwitches(context: Context, @StringRes title: Int, rows: List<SettingItem>): List<SettingItem> =
        of(title, summary = { prefs ->
            rows.filterIsInstance<SettingItem.Toggle>().filter { it.shownIn(prefs) && it.get(prefs) }
                .map { context.getString(it.title) }
                .let { com.supernova.launcher.ui.ListWords.join(context, it) }
                .ifEmpty { context.getString(com.supernova.launcher.R.string.mode_off) }
        }, rows = rows)

    // A block's name inside a fold ("Icons", "Background"), over the rows
    // after it; a label only, not a row a search lands on.
    fun label(@StringRes title: Int, visibleIf: (LauncherPrefs) -> Boolean = { true }): SettingItem =
        SettingItem.Row(
            title, onClick = {}, visibleIf = visibleIf,
            look = SettingItem.RowLook(end = 0, role = SettingItem.RowRole.LABEL)
        ).nested()

    // The head alone, for a page that nests its rows itself (.nested()).
    fun head(
        @StringRes title: Int,
        visibleIf: (LauncherPrefs) -> Boolean = { true },
        summary: (LauncherPrefs) -> CharSequence?
    ): SettingItem =
        SettingItem.Row(
            title, subtitle = summary, onClick = {}, visibleIf = visibleIf,
            look = SettingItem.RowLook(end = 0, role = SettingItem.RowRole.FOLD)
        )

    // The summary's values, each under its name: "Side 8 · Top 4 · Bottom 4".
    fun named(context: Context, vararg values: Pair<Int, Int>): String =
        values.joinToString(" · ") { (name, value) ->
            context.getString(com.supernova.launcher.R.string.fold_named_value, context.getString(name), value)
        }

    // Two of them across and down under one name: "Padding 8 × 4".
    fun pair(context: Context, @StringRes name: Int, across: Int, down: Int): String =
        context.getString(com.supernova.launcher.R.string.fold_pair_value, context.getString(name), across, down)

    // One value alone, which its row names.
    fun dp(context: android.content.Context, vararg values: Int): String =
        context.getString(com.supernova.launcher.R.string.padding_dp_value, values.last()).let { last ->
            (values.dropLast(1).map(Int::toString) + last).joinToString(" · ")
        }
}
