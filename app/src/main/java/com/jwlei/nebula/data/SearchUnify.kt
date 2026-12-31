package com.jwlei.nebula.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// Nebula: every search behaves the same now, whichever bar starts it; the
// bars differ only in how they look. Each bar had its own Search the web
// (desktop, drawer and feed "web" in the search bar config) and the drawer's
// field could hand its taps to the search window ("globalOnTap"). Those go;
// the one Search the web is the home bar's as it was, which is the search
// most people see first, else the Search page's.
object SearchUnify {

    private val CONFIG = stringPreferencesKey("search_bar_config")
    private val WEB = booleanPreferencesKey("search_web")

    private val json = Json { ignoreUnknownKeys = true }

    private val BARS = listOf("desktop", "drawer")
    private const val FEED = "feed"
    private const val OWN_WEB = "web"
    private const val GLOBAL_ON_TAP = "globalOnTap"

    // The config without the per-bar behaviour, and the one Search the web;
    // null when it holds none to carry.
    data class Carried(val config: String, val web: Boolean)

    fun carried(config: String, web: Boolean): Carried? {
        val root = config.takeIf { it.isNotBlank() }
            ?.let { runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull() }
        return root?.takeIf(::isStale)?.let { stale ->
            val homeWeb = (stale["desktop"] as? JsonObject)?.get(OWN_WEB)
                ?.let { runCatching { it.jsonPrimitive.booleanOrNull }.getOrNull() }
            Carried(withoutBehaviour(stale), homeWeb ?: web)
        }
    }

    private fun isStale(root: JsonObject): Boolean = FEED in root ||
        BARS.any { name -> (root[name] as? JsonObject)?.let { OWN_WEB in it || GLOBAL_ON_TAP in it } == true }

    // The config's look alone, "" where nothing but behaviour was set.
    private fun withoutBehaviour(root: JsonObject): String {
        val kept = JsonObject(
            root.filterKeys { it != FEED }.mapValues { (name, value) ->
                if (name in BARS && value is JsonObject) JsonObject(value - OWN_WEB - GLOBAL_ON_TAP) else value
            }
        )
        return if (kept.values.all { it is JsonObject && it.isEmpty() }) "" else kept.toString()
    }

    // A backup's settings, carried as the store's are.
    fun carried(prefs: LauncherPrefs): LauncherPrefs {
        val carried = carried(prefs.search.searchBarConfig, prefs.search.searchWeb) ?: return prefs
        return prefs.withSearch { copy(searchBarConfig = carried.config, searchWeb = carried.web) }
    }

    object Migration : DataMigration<Preferences> {
        private fun of(values: Preferences) =
            carried(values[CONFIG].orEmpty(), values[WEB] ?: LauncherPrefs().search.searchWeb)

        override suspend fun shouldMigrate(currentData: Preferences): Boolean = of(currentData) != null

        override suspend fun migrate(currentData: Preferences): Preferences {
            val carried = of(currentData) ?: return currentData
            return currentData.toMutablePreferences().apply {
                this[CONFIG] = carried.config
                this[WEB] = carried.web
            }
        }

        override suspend fun cleanUp() = Unit
    }
}
