package com.supernova.launcher.ui.settings

import com.supernova.launcher.R

// Nebula: rows that are only a way into their picker. A settings search hit
// on one opens the picker over its page, where a hit on any other row only
// lands on it: a second tap on the same name was needed (U15).
internal object SearchOpens {

    private val PICKERS = setOf(R.string.choose_private_apps, R.string.choose_hidden_apps)

    // What a hit on row does once its page is open, null for nothing more.
    fun pickerOf(row: SettingItem?): (() -> Unit)? =
        (row as? SettingItem.Row)?.takeIf { it.title in PICKERS }?.onClick
}
