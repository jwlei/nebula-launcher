package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs

// Nebula: a row that only explains. It has no title of its own, so the
// settings search leaves it out, and it takes no taps.
internal fun noticeRow(text: CharSequence, visibleIf: (LauncherPrefs) -> Boolean = { true }): SettingItem =
    SettingItem.Row(
        0,
        onClick = {},
        visibleIf = visibleIf,
        titleText = text,
        look = SettingItem.RowLook(role = SettingItem.RowRole.NOTICE, end = 0)
    )
