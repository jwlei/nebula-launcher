package com.jwlei.nebula.data

import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.DrawerTabSet

// Nebula: where a newly installed app goes in the drawer (New apps go to): on
// the New tab until it is moved out or cleared, into one of the person's own
// tabs, or nowhere but the All list. Which are on the New tab is kept with the
// usage counts (UsageKeys.newApps): history, not a setting. Pure, for tests.
object NewApps {

    // DrawerExtras.newAppsTo: a group tab's id, or one of these. DEFAULT is
    // the All list, and the New tab while All is hidden: listed nowhere, a new
    // app could not be found. No group's id holds a '|'.
    const val DEFAULT = ""
    const val NEW_TAB = "|new"

    // The tab's id, NEW_TAB, or null for the All list alone, as with the tab
    // bar off. A tab since deleted counts as DEFAULT.
    fun target(prefs: LauncherPrefs, tabs: List<String>): String? {
        val picked = DrawerExtras.of(prefs).newAppsTo
        return when {
            prefs.drawer.drawerTabBar == DrawerTabBar.NONE -> null
            picked in tabs -> picked
            picked == NEW_TAB || DrawerTabSet.hidesAll(prefs, tabs.isNotEmpty()) -> NEW_TAB
            else -> null
        }
    }

    // The apps installed since the last scan, by their install times, so an
    // install missed while Nebula was not running counts too. until: the
    // latest one that scan saw; null before the first, when none is new.
    fun since(until: Long?, apps: List<LaunchableApp>): List<LaunchableApp> =
        if (until == null) emptyList() else apps.filter { it.installTime > until }

    fun latest(until: Long?, apps: List<LaunchableApp>): Long =
        maxOf(until ?: 0L, apps.maxOfOrNull { it.installTime } ?: 0L)

    // Those the New tab or the picked tab takes: a work app has the Work tab,
    // the private space its own.
    fun sorted(apps: List<LaunchableApp>, prefs: LauncherPrefs): List<LaunchableApp> =
        apps.filterNot { it.privateSpace || (it.work && prefs.drawer.drawerWorkTab) }

    fun keyOf(app: LaunchableApp): String = "${app.userSerial}/${app.packageName}/${app.className}"

    // The keys of the apps with a dot, of those not opened since they came
    // (UsageKeys.unopened, "key=when"). Every mark is kept until its app is
    // opened or uninstalled, so a change of the setting counts for it too.
    fun dotted(marks: Set<String>, badge: BadgePrefs, now: Long): Set<String> =
        if (!badge.newAppDot) {
            emptySet()
        } else {
            marks.filter { now - (it.substringAfterLast('=').toLongOrNull() ?: 0L) < badge.newAppDotFades.ms }
                .mapTo(HashSet()) { it.substringBeforeLast('=') }
        }

    fun marked(marks: Set<String>, apps: List<LaunchableApp>, now: Long): Set<String> {
        val keys = apps.filterNot { it.privateSpace }.map(::keyOf)
        return opened(marks, keys.toSet()) + keys.map { "$it=$now" }
    }

    fun opened(marks: Set<String>, keys: Set<String>): Set<String> =
        marks.filterNotTo(HashSet()) { it.substringBeforeLast('=') in keys }

    // The keys the person has placed: in a tab, or in a folder the drawer
    // shows. A smart folder takes its apps by itself, so it moves none out,
    // and a folder no tab holds is out of reach while All is hidden.
    fun placed(groups: List<DrawerGroup>, allHidden: Boolean): Set<String> {
        val (tabs, folders) = groups.partition { it.type == DrawerGroupType.TAB }
        val reached = if (allHidden) {
            tabs.flatMap { TabFolders.inTab(it, folders) }
                .flatMapTo(HashSet()) { TabFolders.nestedIds(it, folders) + it.id }
        } else {
            folders.mapTo(HashSet()) { it.id }
        }
        return (tabs + folders.filter { it.id in reached }).filterNot { it.smart }
            .flatMapTo(HashSet()) { it.members }
    }

    // Without an uninstalled package's: installed again, it is new again only
    // where new apps go to the New tab then.
    fun without(keys: Set<String>, packageName: String, userSerial: Long): Set<String> =
        keys.filterNotTo(HashSet()) { it.startsWith("$userSerial/$packageName/") }
}
