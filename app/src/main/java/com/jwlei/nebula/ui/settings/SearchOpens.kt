package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R

// Nebula: rows that are only a way into their picker. A settings search hit
// on one opens the picker over its page, where a hit on any other row only
// lands on it: a second tap on the same name was needed (U15).
internal object SearchOpens {

    private val PICKERS = setOf(R.string.choose_private_apps, R.string.choose_hidden_apps)

    // Where a hit on row goes instead of to the row: where a link leads, or the
    // place of a setting that has none on its page. Null for the row itself.
    fun placeOf(row: SettingItem?): (() -> Unit)? = (row as? SettingItem.SectionLink)?.onClick ?: row?.ownPlace

    // What a hit on row does once its page is open, null for nothing more.
    fun pickerOf(row: SettingItem?): (() -> Unit)? =
        (row as? SettingItem.Row)?.takeIf { it.title in PICKERS }?.onClick
}
