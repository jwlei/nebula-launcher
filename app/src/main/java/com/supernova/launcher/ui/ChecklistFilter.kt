package com.supernova.launcher.ui

import android.content.Context
import androidx.core.content.edit
import com.supernova.launcher.R

// Nebula: an AppChecklist's choice between some of its rows and all of them.
// It changes what is listed, never what is saved.
class ChecklistFilter<T> private constructor(
    // What the shorter list is called, beside All apps.
    val label: String,
    // Kept for the next list; else each opens on the shorter one.
    val remembered: Boolean,
    val hides: (T) -> Boolean
) {
    companion object {
        // Upstream's (#257): without the apps another drawer group holds.
        fun <T> ungrouped(context: Context, elsewhere: (T) -> Boolean) =
            ChecklistFilter(context.getString(R.string.checklist_ungrouped), remembered = true, elsewhere)

        // What the group it is in (a tab, a folder) already holds.
        fun <T> inGroup(context: Context, outside: (T) -> Boolean) =
            ChecklistFilter(context.getString(R.string.checklist_in_group), remembered = false, outside)

        // The rows left with those out. A ticked one always stays.
        fun kept(rows: List<Int>, out: Set<Int>, ticked: (Int) -> Boolean): List<Int> =
            rows.filter { it !in out || ticked(it) }

        // The remembered choice, under upstream's own key.
        fun readShort(context: Context): Boolean =
            runCatching { prefs(context).getBoolean(KEY_HIDE_PLACED, true) }.getOrDefault(true)

        fun writeShort(context: Context, on: Boolean) {
            runCatching { prefs(context).edit { putBoolean(KEY_HIDE_PLACED, on) } }
        }

        private fun prefs(context: Context) = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)

        private const val UI_PREFS = "checklist_ui_state"
        private const val KEY_HIDE_PLACED = "hide_placed"
    }
}
