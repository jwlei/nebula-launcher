package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.settings.SettingItem.HiddenBy.Needs

// Nebula: what a settings search result says of a row that can do nothing now:
// the setting it needs, whether that hides the row on its page or greys it
// there, or the reason the row itself gives.
internal object HitNeeds {

    fun hidden(context: Context, by: SettingItem.HiddenBy): String =
        context.getString(text(by.needs), context.getString(by.setting))

    // items: the row's page, which has the row it waits on. Null for one that works.
    fun greyed(context: Context, row: SettingItem, items: List<SettingItem>, prefs: LauncherPrefs): String? {
        val waits = row.waitingOn(prefs) ?: return row.blockedBy(prefs)?.let(context::getString)
        val on = RowSpot.over(row, waits, items) { it.shownIn(prefs) }.on(items) { it.shownIn(prefs) }
        return context.getString(text(needs(on, prefs)), context.getString(waits))
    }

    // Which way the row waited on has to go: a switch the other way than it
    // is; any other row, depends on what it is set to.
    fun needs(on: SettingItem?, prefs: LauncherPrefs): Needs = when {
        on !is SettingItem.Toggle -> Needs.OTHER
        on.get(prefs) -> Needs.OFF
        else -> Needs.ON
    }

    @StringRes
    private fun text(needs: Needs): Int = when (needs) {
        Needs.ON -> R.string.settings_search_needs_on
        Needs.OFF -> R.string.settings_search_needs_off
        Needs.OTHER -> R.string.settings_search_depends_on
    }
}
