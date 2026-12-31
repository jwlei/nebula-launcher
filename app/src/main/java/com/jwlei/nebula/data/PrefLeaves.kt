package com.jwlei.nebula.data

import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.ui.LabelConfig
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.theme.StyleConfig
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

// Nebula: the settings that differ in two setups, one value at a time, down
// into the ones that keep many in one text (DrawerExtras, HomeScreens): so
// that each can be asked whether a row of the settings pages tells of it
// (BackupKinds), and what none does isn't passed over.
internal object PrefLeaves {

    // field: the setting (LauncherPrefs); path: where in its text the value
    // is, empty for a plain one. brought: the setup now with that value of
    // the other's alone; kept: the other with this one's.
    class Leaf(
        val field: String,
        val path: List<String>,
        val brought: LauncherPrefs,
        val kept: LauncherPrefs
    )

    fun of(now: LauncherPrefs, then: LauncherPrefs): List<Leaf> {
        val here = stored(now)
        val there = stored(then)
        return Pref.all.flatMap { spec ->
            val a = spec.stored(here)
            val b = spec.stored(there)
            val texts = objectOf(a) to objectOf(b)
            val (from, to) = texts
            if (a == b) {
                emptyList()
            } else if (from == null || to == null) {
                listOf(Leaf(spec.field, emptyList(), with(here, spec, b), with(there, spec, a)))
            } else {
                differing(from, to).map { path ->
                    Leaf(
                        spec.field, path,
                        with(here, spec, from.with(path, to.at(path)).toString()),
                        with(there, spec, to.with(path, from.at(path)).toString())
                    )
                }
            }
        }
    }

    // Each text as this build writes it, so one from an older build differs
    // only where it says something else.
    private fun stored(prefs: LauncherPrefs): Preferences = mutablePreferencesOf().also {
        val even = prefs
            .withDrawer { copy(drawerExtras = DrawerExtras.of(prefs).encode()) }
            .withHome { copy(homeScreens = HomeScreens.of(prefs).encode()) }
            .withLabels { copy(labelConfig = LabelConfig.decode(prefs.labels.labelConfig).encode()) }
            .withSearch { copy(searchBarConfig = SearchBarConfig.decode(prefs.search.searchBarConfig).encode()) }
            .withColors { copy(styleConfig = StyleConfig.decode(prefs.colors.styleConfig).encode()) }
            .withIcons { copy(themedIconLook = ThemedIconLook.of(prefs).encode()) }
        LauncherPreferences.writeAll(it, even)
    }

    private fun with(values: Preferences, spec: PrefSpec<*>, raw: Any?): LauncherPrefs {
        val target = values.toMutablePreferences()
        if (raw == null) target.remove(spec.key) else spec.store(target, raw)
        return LauncherPreferences.decode(target)
    }

    // The object a text holds, an empty one for no text; null for anything else.
    private fun objectOf(raw: Any?): JsonObject? = when {
        raw !is String -> null
        raw.isEmpty() -> JsonObject(emptyMap())
        else -> runCatching { Json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
    }

    // A default is not stored, so an object only one of them has is
    // compared with an empty one.
    private fun differing(a: JsonObject, b: JsonObject): List<List<String>> = (a.keys + b.keys).flatMap { key ->
        val from = a[key]
        val to = b[key]
        val inside = (from is JsonObject || from == null) && (to is JsonObject || to == null)
        when {
            from == to -> emptyList()
            inside -> differing(from as? JsonObject ?: NONE, to as? JsonObject ?: NONE).map { listOf(key) + it }
                .ifEmpty { listOf(listOf(key)) }
            else -> listOf(listOf(key))
        }
    }

    private fun JsonObject.at(path: List<String>): JsonElement? =
        path.fold(this as JsonElement?) { inside, key -> (inside as? JsonObject)?.get(key) }

    private fun JsonObject.with(path: List<String>, value: JsonElement?): JsonObject {
        val key = path.first()
        val next = if (path.size == 1) value else (get(key) as? JsonObject ?: NONE).with(path.drop(1), value)
        return JsonObject(if (next == null) this - key else this + (key to next))
    }

    private val NONE = JsonObject(emptyMap())
}
