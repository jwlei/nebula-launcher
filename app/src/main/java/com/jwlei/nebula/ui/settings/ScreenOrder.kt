package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs

// Nebula: rows about things down the screen, listed as those stand there now
// (SettingItem.standsAt): the drawer's distances, whose bars are put in order.
internal object ScreenOrder {

    // rows with each run of such rows sorted; the others keep their places.
    fun sorted(rows: List<SettingItem>, prefs: LauncherPrefs): List<SettingItem> {
        val out = ArrayList<SettingItem>(rows.size)
        var at = 0
        while (at < rows.size) {
            val run = rows.drop(at).takeWhile { it.standsAt != null }
            if (run.isEmpty()) out += rows[at++] else {
                out += run.sortedBy { it.standsAt?.invoke(prefs) ?: 0 }
                at += run.size
            }
        }
        return out
    }
}
