package com.jwlei.nebula.ui.settings

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.AppStores

// Nebula: Check for updates, in the main list's Nebula card. Nebula has no
// internet permission, so it can't look for a new version itself: the row
// opens the place this install gets its updates from. That is the store that
// installed it, on Nebula's page there, or Obtainium. For an APK put on by
// hand it is the latest release on GitHub.
object UpdateCheck {

    fun link(context: Context): SettingItem.SectionLink {
        val source = source(context)
        return SettingItem.SectionLink(
            R.string.check_updates,
            icon = R.drawable.ic_settings_update,
            subtitle = {
                source?.let { context.getString(R.string.check_updates_store_summary, nameOf(context, it)) }
                    ?: context.getString(R.string.check_updates_summary)
            },
            onClick = { open(context, source) }
        )
    }

    // The row is on no page the search index reads, so the search is given
    // the words it goes by.
    fun searchName(context: Context): String =
        context.getString(R.string.check_updates) + " " + context.getString(R.string.check_updates_keywords)

    // The installer, when it is one to get updates from; null for GitHub. A
    // file manager or a browser can be named as the installer too, but has no
    // app pages.
    internal fun sourceOf(installer: String?, hasAppPages: (String) -> Boolean): String? =
        installer?.takeIf { it in OBTAINIUM || hasAppPages(it) }

    private fun source(context: Context): String? {
        val page = Intent(Intent.ACTION_VIEW, "market://details?id=${context.packageName}".toUri())
        return sourceOf(AppStores.installerOf(context, context.packageName)) { installer ->
            Intent(page).setPackage(installer).resolveActivity(context.packageManager) != null
        }
    }

    private fun open(context: Context, source: String?) {
        val opened = source != null && AppStores.showApp(context, context.packageName)
        if (!opened) AboutLinks.open(context, AboutLinks.latestReleaseUrl(context))
    }

    private fun nameOf(context: Context, packageName: String): CharSequence {
        val pm = context.packageManager
        return runCatching { pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)) }.getOrDefault(packageName)
    }

    // It has no app pages: AppStores.showApp opens its list of apps.
    private val OBTAINIUM = setOf("dev.imranr.obtainium", "dev.imranr.obtainium.fdroid")
}
