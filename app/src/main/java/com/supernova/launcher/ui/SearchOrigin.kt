package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite

// Nebula (D1): where a search was started. Each search bar has its own
// Search the web; every other way in (a gesture, the Home button, a
// shortcut, an intent) the Search page's.
enum class SearchOrigin {
    DESKTOP_BAR,

    // The drawer's field, its in-place filter, and the search window it
    // hands its taps to (Drawer search opens global search).
    DRAWER_BAR,
    FEED_BAR,
    OTHER
}

object WebSearch {

    // Whether a search from origin searches the web. A bar not yet set
    // follows the Search page's switch, as every search did before.
    fun on(prefs: LauncherPrefs, origin: SearchOrigin): Boolean {
        val config = SearchBarConfig.decode(prefs.searchBarConfig)
        val own = when (origin) {
            SearchOrigin.DESKTOP_BAR -> config.desktop.web
            SearchOrigin.DRAWER_BAR -> config.drawer.web
            SearchOrigin.FEED_BAR -> config.feed.web
            SearchOrigin.OTHER -> null
        }
        return own ?: prefs.searchWeb
    }

    // The prefs a search session reads, its origin's switch in searchWeb's
    // place: the results, the provider chips and the web row need no more.
    fun session(prefs: LauncherPrefs, origin: SearchOrigin): LauncherPrefs {
        val web = on(prefs, origin)
        return if (web == prefs.searchWeb) prefs else prefs.copy(searchWeb = web)
    }

    // Whether any search reaches the web: the engine and chips rows wait on it.
    fun anyOn(prefs: LauncherPrefs): Boolean = SearchOrigin.entries.any { on(prefs, it) }

    // One bar's switch.
    fun barWrites(prefs: LauncherPrefs, origin: SearchOrigin, on: Boolean): List<PrefWrite<*>> {
        val config = SearchBarConfig.decode(prefs.searchBarConfig)
        val next = when (origin) {
            SearchOrigin.DESKTOP_BAR -> config.copy(desktop = config.desktop.copy(web = on))
            SearchOrigin.DRAWER_BAR -> config.copy(drawer = config.drawer.copy(web = on))
            SearchOrigin.FEED_BAR -> config.copy(feed = config.feed.copy(web = on))
            SearchOrigin.OTHER -> return listOf(PrefWrite(Pref.searchWeb, on))
        }
        return listOf(PrefWrite(Pref.searchBarConfig, next.encode()))
    }

    // The Search page's switch, for the other searches. A bar still
    // following it keeps the value it had, so only the other searches change.
    fun otherWrites(prefs: LauncherPrefs, on: Boolean): List<PrefWrite<*>> {
        val config = SearchBarConfig.decode(prefs.searchBarConfig)
        val was = prefs.searchWeb
        val pinned = config.copy(
            desktop = config.desktop.copy(web = config.desktop.web ?: was),
            drawer = config.drawer.copy(web = config.drawer.web ?: was),
            feed = config.feed.copy(web = config.feed.web ?: was)
        )
        return listOf(PrefWrite(Pref.searchWeb, on), PrefWrite(Pref.searchBarConfig, pinned.encode()))
    }
}
