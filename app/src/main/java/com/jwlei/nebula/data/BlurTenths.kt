package com.jwlei.nebula.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey

// Nebula: blur is kept in tenths of a percent (0-1000), so its stepper can
// move it by 0.1. It was whole percents (0-100) before: the store is
// converted once, and a backup written before is converted as it is read.
object BlurTenths {

    const val PER_PERCENT = 10

    // The first backup version that holds blur in tenths.
    const val BACKUP_VERSION = 2

    // Every surface's blur, as the store names them (Pref).
    private val KEYS = listOf(
        "drawer_bg_blur", "home_bg_blur", "dock_bg_blur", "folder_bg_blur", "popup_bg_blur",
        "search_bar_bg_blur", "cards_bg_blur", "drawer_search_bar_bg_blur", "feed_bg_blur"
    ).map(::intPreferencesKey)

    private val CONVERTED = booleanPreferencesKey("blur_in_tenths")

    fun fromPercent(percent: Int): Int = (percent * PER_PERCENT).coerceIn(0, Pref.BG_BLUR_MAX)

    // A backup's settings, from before tenths.
    fun fromPercent(prefs: LauncherPrefs): LauncherPrefs = prefs
        .withDrawer {
            copy(
                drawerBgBlur = fromPercent(prefs.drawer.drawerBgBlur),
                drawerSearchBarBgBlur = fromPercent(prefs.drawer.drawerSearchBarBgBlur)
            )
        }
        .withHome { copy(homeBgBlur = fromPercent(prefs.home.homeBgBlur)) }
        .withDock { copy(dockBgBlur = fromPercent(prefs.dock.dockBgBlur)) }
        .withFolders { copy(folderBgBlur = fromPercent(prefs.folders.folderBgBlur)) }
        .withMenu { copy(popupBgBlur = fromPercent(prefs.menu.popupBgBlur)) }
        .withSearch { copy(searchBarBgBlur = fromPercent(prefs.search.searchBarBgBlur)) }
        .withColors { copy(cardsBgBlur = fromPercent(prefs.colors.cardsBgBlur)) }
        .withFeed { copy(feedBgBlur = fromPercent(prefs.feed.feedBgBlur)) }

    // A new install has none to convert and is only marked.
    fun convert(values: Preferences): Preferences = values.toMutablePreferences().apply {
        KEYS.forEach { key -> values[key]?.let { this[key] = fromPercent(it) } }
        this[CONVERTED] = true
    }

    object Migration : DataMigration<Preferences> {
        override suspend fun shouldMigrate(currentData: Preferences): Boolean = currentData[CONVERTED] != true
        override suspend fun migrate(currentData: Preferences): Preferences = convert(currentData)
        override suspend fun cleanUp() = Unit
    }
}
