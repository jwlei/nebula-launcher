package com.jwlei.nebula.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jwlei.nebula.Diagnostics
import kotlinx.coroutines.flow.first

// Nebula: an unreadable file is replaced with an empty one, as the main
// store's is (StoreRecovery): else the launcher crashes on every start until
// its data, layout included, is cleared. Only counts and recents go. The
// migration runs on the empty store after this, and moves only what the main
// store still holds. Above the store, as this file's fields are set in order.
internal val usageCorruptionHandler = ReplaceFileCorruptionHandler<Preferences> { failure ->
    Diagnostics.caught("read usage store", failure)
    emptyPreferences()
}

// Usage data in a file of its own. Launch counts and recents are written on
// every app launch, the dock page on every dock swipe, and a store write
// rewrites its whole file: kept in the main store, each of those rewrote the
// home screen layout and its inline icons, and re-emitted every setting.
//
// Device-local, like the gate flags left in the main store: not part of
// LauncherPrefs, never backed up, untouched by a reset.
val Context.nebulaUsageStore by preferencesDataStore(
    name = RenamedFiles.USAGE,
    produceMigrations = { context ->
        listOf(UsageMigration { context.nebulaStore }, usageRenamed { OldGrants.read(context) })
    },
    corruptionHandler = usageCorruptionHandler
).whole()

// Nebula: after the split above, so an install that never made it counts too.
// Something in this store means Nebula was in use here before its classes were
// renamed, and Android has just dropped what it kept by their names: the
// "Finish updating" guide is due (UpdateGuide). Never on a fresh install, nor
// on a new phone Android restored to: this store isn't backed up, so there it
// is empty. With it goes what Android had allowed (OldGrants), as the lists
// that tell are cleaned by a restart.
internal fun usageRenamed(oldGrants: () -> Set<String>) = RenamedClasses.Migration {
    it[UsageKeys.updatedAcrossRename] = true
    it[UsageKeys.oldGrants] = oldGrants()
}

object UsageKeys {
    // "userSerial/pkg/cls=count" entries, for most-used sort.
    val launchCounts: Preferences.Key<Set<String>> = stringSetPreferencesKey("launch_counts")

    // "key=epochMillis" for the most recently opened apps (the drawer's
    // recents row).
    val recentLaunches: Preferences.Key<Set<String>> = stringSetPreferencesKey("recent_launches")

    // The last shown dock page for dockRememberPosition. Positional state,
    // not configuration.
    val dockPageState: Preferences.Key<Int> = intPreferencesKey("dock_page_state")

    // Recent search queries, newest first, '\n'-joined (a string set would
    // lose recency order).
    val searchRecents: Preferences.Key<String> = stringPreferencesKey("search_recents")

    // The tab last picked over the empty search window's apps (#590), by
    // name. Never in the main store, so not in `all`.
    val searchAppTab: Preferences.Key<String> = stringPreferencesKey("search_app_tab")

    // Nebula: the icon packs last picked from (RecentPacks), and the release
    // whose What's new was opened or dismissed (WhatsNewCard), by its order.
    val recentIconPacks: Preferences.Key<String> = stringPreferencesKey("recent_icon_packs")
    val whatsNewSeen: Preferences.Key<Long> = longPreferencesKey("whats_new_seen")

    // Nebula: the apps on the drawer's New tab, by key, and the latest install
    // time a scan has seen (NewApps).
    val newApps: Preferences.Key<Set<String>> = stringSetPreferencesKey("new_apps")
    val newAppsUntil: Preferences.Key<Long> = longPreferencesKey("new_apps_until")

    // Nebula: "key=epochMillis" for each new app not opened yet, which has a dot.
    val unopened: Preferences.Key<Set<String>> = stringSetPreferencesKey("unopened_apps")

    // Nebula: that the marks of dots from before a day ago are gone. Until how
    // long one stays was a setting, it went after a day with its mark left here,
    // and the update would have brought it back.
    val oldDotsGone: Preferences.Key<Boolean> = booleanPreferencesKey("old_dots_gone")

    // Nebula: the "Finish updating" guide (UpdateGuide): that this install came
    // across the update that renamed Nebula's classes (usageRenamed), what
    // Android had allowed it until then (OldGrants), and what of the guide
    // is left. Here and not in the main store, which Android restores on a new
    // phone.
    val updatedAcrossRename: Preferences.Key<Boolean> = booleanPreferencesKey("updated_across_rename")
    val oldGrants: Preferences.Key<Set<String>> = stringSetPreferencesKey("old_grants")
    val updateGuide: Preferences.Key<String> = stringPreferencesKey("update_guide")

    val all: List<Preferences.Key<*>> = listOf(launchCounts, recentLaunches, dockPageState, searchRecents)
}

// An install from before the split holds these keys in the main store: they
// move across on the first read, and leave the main store once they have
// landed. A key this store already holds is the newer one and is kept.
internal class UsageMigration(
    private val mainStore: () -> DataStore<Preferences>
) : DataMigration<Preferences> {

    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val main = mainStore().data.first()
        return UsageKeys.all.any { it in main }
    }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val main = mainStore().data.first()
        val moved = currentData.toMutablePreferences()
        UsageKeys.all.forEach { moved.takeFrom(main, it) }
        return moved
    }

    override suspend fun cleanUp() {
        mainStore().edit { main -> UsageKeys.all.forEach { main.remove(it) } }
    }

    private fun <T> MutablePreferences.takeFrom(source: Preferences, key: Preferences.Key<T>) {
        val value = source[key] ?: return
        if (key !in this) this[key] = value
    }
}
