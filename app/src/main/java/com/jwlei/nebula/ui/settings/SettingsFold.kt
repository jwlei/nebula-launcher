package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.data.LauncherPrefs

// Nebula (I1): a fold, such as "Padding & margins": one row with a short
// summary of what it holds, whose rows sit nested under it and open and
// close with a tap on it, as a switch's nested rows do (SettingsAdapter's
// nests). So it ends where its rows end, a search for one of them opens it
// on the way, its open state is remembered with the page's other folds
// (OpenFolds), and the page's reset still covers its rows.
internal object SettingsFold {

    fun of(
        @StringRes title: Int,
        summary: (LauncherPrefs) -> CharSequence?,
        rows: List<SettingItem>,
        visibleIf: (LauncherPrefs) -> Boolean = { true }
    ): List<SettingItem> =
        listOf(head(title, visibleIf, summary)) + rows.map { it.nested(it.nestLevel + 1) }

    // The same rows on a page of its own, which a tap on the head opens, and a
    // search for one of them opens at that row. They are still the settings
    // page's, for all that goes through its rows.
    fun onPage(
        @StringRes title: Int, rows: List<SettingItem>, open: (rows: List<SettingItem>, at: Int) -> Unit
    ): List<SettingItem> =
        listOf(SettingItem.Row(title, onClick = { open(rows, 0) }).apply { openAt = { open(rows, it) } }) +
            rows.map { it.nested(it.nestLevel + 1) }

    // A fold of switches, its summary the names of those on ("Date,
    // Settings"), or Off.
    fun ofSwitches(context: Context, @StringRes title: Int, rows: List<SettingItem>): List<SettingItem> =
        of(title, summary = { prefs ->
            rows.filterIsInstance<SettingItem.Toggle>().filter { it.shownIn(prefs) && it.get(prefs) }
                .map { context.getString(it.title) }
                .let { com.jwlei.nebula.ui.ListWords.join(context, it) }
                .ifEmpty { context.getString(com.jwlei.nebula.R.string.mode_off) }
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
        values.joinToString(context.getString(com.jwlei.nebula.R.string.separator)) { (name, value) ->
            context.getString(com.jwlei.nebula.R.string.fold_named_value, context.getString(name), value)
        }

    // Two of them across and down under one name: "Padding 8 × 4".
    fun pair(context: Context, @StringRes name: Int, across: Int, down: Int): String =
        context.getString(com.jwlei.nebula.R.string.fold_pair_value, context.getString(name), across, down)
}
