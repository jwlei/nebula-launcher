package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: a row where a setting is looked for that stands on another page: its
// name, how it is set now and the page, and a tap that leads to it there. It
// sets nothing itself, and the settings search leaves it out: that finds the
// setting where it is (SettingItem.elsewhere).
internal class SeeAlso(private val context: Context, private val actions: SettingsCatalogue.Actions) {

    // target: the setting's own row, on the page named so. title: another
    // name for it, where its own says too little away from its page.
    fun row(
        target: SettingItem, @StringRes page: Int, @StringRes title: Int = target.title, @DrawableRes icon: Int = 0
    ): SettingItem = SettingItem.Row(
        title,
        subtitle = { prefs ->
            RowReset.label(context, target, prefs)
                ?.let { context.getString(R.string.set_on_page, it, context.getString(page)) }
        },
        onClick = { actions.openRow(page, target.title) },
        visibleIf = target::shownIn,
        look = SettingItem.RowLook(icon = icon)
    ).apply { elsewhere = true }
}
