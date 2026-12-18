package com.supernova.launcher.data

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf

// Nebula: the writes that put back what other writes change, each setting
// at its value in `before`: the Undo of a whole look put on at once (a
// preset, a theme, Reset all colors).
object PrefRevert {

    fun of(writes: List<PrefWrite<*>>, before: LauncherPrefs): List<PrefWrite<*>> {
        val values = mutablePreferencesOf().also { LauncherPreferences.writeAll(it, before) }
        return writes.mapNotNull { back(it.spec, values) }
    }

    private fun <T : Any> back(spec: PrefSpec<T>, values: Preferences): PrefWrite<T>? =
        typed(spec, spec.stored(values))?.let { PrefWrite(spec, it) }

    // The store holds an enum setting as its value's name.
    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> typed(spec: PrefSpec<T>, raw: Any?): T? = when (spec) {
        is ChoicePref<*> -> spec.choices.firstOrNull { it.name == raw } as T?
        else -> raw as T?
    }
}
