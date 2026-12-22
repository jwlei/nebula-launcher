package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R

// Nebula: Check for updates, in the main list's Nebula card. Nebula has no
// internet permission, so it can't look for a new version itself: the row
// opens the latest release on GitHub. No store carries Nebula, so its line
// says that only Obtainium brings updates by itself.
object UpdateCheck {

    fun link(context: Context): SettingItem.SectionLink = SettingItem.SectionLink(
        R.string.check_updates,
        icon = R.drawable.ic_settings_update,
        subtitle = { context.getString(R.string.check_updates_summary) },
        onClick = { AboutLinks.open(context, AboutLinks.latestReleaseUrl(context)) }
    )

    // The row is on no page the search index reads, so the search is given
    // the words it goes by.
    fun searchName(context: Context): String =
        context.getString(R.string.check_updates) + " " + context.getString(R.string.check_updates_keywords)
}
