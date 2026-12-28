package com.supernova.launcher.ui

import com.google.android.material.tabs.TabLayout
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the dot on a drawer tab that lists an app not opened yet, as the app
// has itself (ItemIcons.isNew): a smart tab, or the one New apps go to names.
internal object TabDots {

    // The tabs with one, by place. All (null) lists nearly every app, so it
    // has one only for an app that no other tab lists.
    fun on(tabs: List<Any?>, unopened: Set<String>, keysOf: (Any?) -> List<String>): Set<Int> {
        if (unopened.isEmpty()) return emptySet()
        val new = tabs.map { tab -> keysOf(tab).filterTo(HashSet()) { it in unopened } }
        val elsewhere = tabs.indices.filter { tabs[it] != null }.flatMapTo(HashSet()) { new[it] }
        return tabs.indices.filterTo(HashSet()) { at ->
            if (tabs[at] == null) !elsewhere.containsAll(new[at]) else new[at].isNotEmpty()
        }
    }

    // Material's own badge. TalkBack says its description in place of the tab's,
    // so it has the tab's name too.
    fun draw(tabs: TabLayout, dotted: Set<Int>, prefs: LauncherPrefs) {
        val (with, without) = (0 until tabs.tabCount).partition { it in dotted }
        without.mapNotNull(tabs::getTabAt).filter { it.badge != null }.forEach { it.removeBadge() }
        with.mapNotNull(tabs::getTabAt).forEach { tab ->
            val name = tab.contentDescription?.toString().orEmpty()
            tab.orCreateBadge.apply {
                backgroundColor = BadgeLook.colorFor(BadgeStyle.DOTS, prefs, iconColor = null)
                setContentDescriptionNumberless(tabs.resources.withNew(name, true))
            }
        }
    }
}
