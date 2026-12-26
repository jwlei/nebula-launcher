package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the settings that read differently in two setups, each as a short
// line under its page's name: "Icon size: 100% → 110%", a switch by how it
// ends up. From the rows of the settings pages (SettingsSearchIndex), so a new
// setting is told of with no work here.
internal class SettingsDiff(
    private val context: Context,
    private val index: SettingsSearchIndex,
    // Whether a value names an app that is private or hidden.
    private val names: (CharSequence) -> Boolean
) {
    class Line(val page: String, val text: String)

    // rows: the ones that have a line.
    class Told(val lines: List<Line>, val rows: List<SettingItem>)

    fun of(now: LauncherPrefs, then: LauncherPrefs): Told {
        val entries = index.differing(now, then)
        val lines = entries.flatMap { entry ->
            val group = entry.row as? SettingItem.LabelGroup
            val texts = if (group != null) labels(group, now, then) else listOf(text(entry, now, then))
            texts.map { Line(entry.sectionLabel, it) }
        }
        return Told(lines, entries.map { it.row })
    }

    private fun text(entry: SettingsSearchIndex.Entry, now: LauncherPrefs, then: LauncherPrefs): String {
        val title = listOf(entry.card, entry.itemLabel).filter { it.isNotEmpty() }
            .joinToString(context.getString(R.string.separator))
        val before = value(entry.row, now).takeUnless { entry.row is SettingItem.Toggle }
        return line(title, before, value(entry.row, then))
    }

    // The label card is several settings in one row: a line for each that differs.
    private fun labels(group: SettingItem.LabelGroup, now: LauncherPrefs, then: LauncherPrefs): List<String> {
        fun switch(title: Int, on: (LauncherPrefs) -> Boolean) =
            context.getString(if (on(then)) R.string.mode_on else R.string.mode_off)
                .takeIf { on(now) != on(then) }?.let { line(context.getString(title), null, it) }

        fun change(title: Int, value: (LauncherPrefs) -> String) =
            line(context.getString(title), value(now), value(then)).takeIf { value(now) != value(then) }

        return listOfNotNull(
            switch(R.string.show_labels, group.shown),
            change(R.string.label_size) { group.sizeDisplay(group.size(it)) },
            change(R.string.label_font) { group.font(it).toString() },
            switch(R.string.label_single_line, group.singleLine)
        )
    }

    // before: null to tell only how it ends up.
    private fun line(title: String, before: String?, after: String?): String = when {
        after == null || before == after -> title
        before == null -> context.getString(R.string.auto_backup_setting, title, after)
        else -> context.getString(
            R.string.auto_backup_setting, title, context.getString(R.string.auto_backup_change, before, after)
        )
    }

    // Null for one too long for a line, as a sentence that describes the row
    // is, or not to be shown.
    private fun value(row: SettingItem, prefs: LauncherPrefs): String? =
        RowReset.label(context, row, prefs)?.toString()?.trim()?.replace(" %", "\u00A0%")
            ?.takeIf { it.isNotEmpty() && it.length <= LONGEST && !names(it) }

    private companion object {
        const val LONGEST = 24
    }
}
