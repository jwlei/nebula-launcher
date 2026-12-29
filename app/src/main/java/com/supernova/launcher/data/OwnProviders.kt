package com.supernova.launcher.data

import com.supernova.launcher.search.CustomSearchChip
import com.supernova.launcher.ui.SearchBarConfig
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Nebula: the user's own "Search with" providers in a backup of Supernova's
// (0.4.0 on), where they are a setting of their own, brought to where they are
// kept here (SearchBarConfig.providers). Nebula never stored that setting, so
// the store has none to move and it is not among RetiredPrefs.
object OwnProviders {

    private const val FIELD = "customSearchChips"

    // backup: the backup's settings as written. What Nebula's own place for
    // them holds comes first: only a backup of its own has any there.
    fun carried(prefs: LauncherPrefs, backup: JsonObject?): LauncherPrefs {
        val raw = (backup?.get(FIELD) as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
        val brought = CustomSearchChip.decode(raw)
        val config = SearchBarConfig.decode(prefs.searchBarConfig)
        return if (brought.isEmpty() || config.providers.isNotEmpty()) {
            prefs
        } else {
            prefs.copy(searchBarConfig = config.copy(providers = brought).encode())
        }
    }
}
