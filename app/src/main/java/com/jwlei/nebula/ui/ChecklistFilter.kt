package com.jwlei.nebula.ui

import android.content.Context
import androidx.core.content.edit
import com.jwlei.nebula.R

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

        // What the list it is in already holds: a tab's, All's beside tabs, or
        // else a folder's or the drawer's one list.
        fun <T> inList(context: Context, tab: Boolean, outside: (T) -> Boolean): ChecklistFilter<T> {
            val label = if (tab) R.string.checklist_in_tab else R.string.checklist_in_list
            return ChecklistFilter(context.getString(label), remembered = false, outside)
        }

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
