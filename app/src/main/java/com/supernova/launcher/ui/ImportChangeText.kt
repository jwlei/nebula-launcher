package com.supernova.launcher.ui

import android.content.res.Resources
import com.supernova.launcher.R
import com.supernova.launcher.data.imports.ImportChange

// Nebula: what the dialog before bringing another launcher's home screen
// over says it does: the settings it changes with that home screen are
// named, so "Your other settings stay" holds for the rest. With none to name
// it says only that: upstream's text (import_confirm_other_look) always lists
// the looks, also where the backup brings none.
internal object ImportChangeText {

    fun confirm(res: Resources, changes: Set<ImportChange>): String {
        if (changes.isEmpty()) return res.getString(R.string.import_confirm_other)
        val named = ImportChange.entries.filter { it in changes }.joinToString(", ") { res.getString(label(it)) }
        return res.getString(R.string.import_confirm_other_changes, named)
    }

    private fun label(change: ImportChange): Int = when (change) {
        ImportChange.STYLE -> R.string.import_change_style
        ImportChange.HOME_GRID -> R.string.import_change_home_grid
        ImportChange.DOCK -> R.string.import_change_dock
        ImportChange.DRAWER_GRID -> R.string.import_change_drawer_grid
        ImportChange.FOLDERS -> R.string.import_change_folders
        ImportChange.ICON_SIZES -> R.string.import_change_icon_sizes
        ImportChange.LABELS -> R.string.import_change_labels
        ImportChange.ICON_PACK -> R.string.import_change_icon_pack
        ImportChange.SEARCH_BAR -> R.string.import_change_search_bar
        ImportChange.OVERLAP -> R.string.import_change_overlap
    }
}
