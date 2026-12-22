package com.supernova.launcher.search

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import com.supernova.launcher.R
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.PackageLock

// Nebula: "youtube.com" offers "Open in YouTube" when an installed app, not a
// browser, takes links to that site. Asking PackageManager is a binder call
// per query, so this runs in the orchestrator's slow tier.
class SiteAppProvider(private val context: Context) : SearchProvider {

    override val id: String = ID

    private val pm: PackageManager get() = context.packageManager

    // The apps that open any web page are asked each time, with the site's:
    // kept from the first search, a browser installed since was taken for
    // the site's own app ("Open in" the new browser).
    override fun search(query: String): List<SearchResult> {
        val url = QuickActions.site(query.trim())?.takeIf { it.startsWith("https://") }
        val app = url?.let { pick(handlers(it), handlers(ANY_PAGE), context.packageName) }
            ?.takeUnless { hidden(context.appGraph.preferences.latest, it) }
        return listOfNotNull(app?.let { row(url, it) })
    }

    private fun handlers(url: String): Set<String> =
        pm.queryIntentActivities(view(url), PackageManager.MATCH_ALL)
            .mapTo(LinkedHashSet()) { it.activityInfo.packageName }

    private fun row(url: String, pkg: String): SearchResult.Action? {
        val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)) }.getOrNull()
        return label?.let {
            SearchResult.Action(
                id = "$ID/$pkg", label = context.getString(R.string.search_open_in_app, it),
                icon = R.drawable.ic_search_site, intent = view(url).setPackage(pkg),
                detail = url.substringAfter("://"),
                // Next to the site's own row; Enter still opens the site.
                quick = true, onEnter = false, app = it.toString()
            )
        }
    }

    private fun view(url: String): Intent =
        Intent(Intent.ACTION_VIEW, url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)

    companion object {
        const val ID = "site_app"
        private const val ANY_PAGE = "https://example.com/"

        // The first app that takes the site's links and isn't a browser (or
        // Nebula). Pure, for the JVM tests.
        fun pick(handlers: Collection<String>, browsers: Set<String>, self: String): String? =
            handlers.firstOrNull { it != self && it !in browsers }

        // The row names the app: left out for a private one, as "Search with"
        // leaves it out (PackageLock.hidesProvider), unless Show Private apps
        // in search is on. Its tap is behind the lock either way (guardStart).
        fun hidden(prefs: LauncherPrefs?, pkg: String): Boolean =
            PackageLock.hidesProvider(prefs, pkg) && prefs?.privateAppsInSearch != true
    }
}
