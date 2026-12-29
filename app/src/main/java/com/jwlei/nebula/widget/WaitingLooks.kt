package com.jwlei.nebula.widget

import android.content.SharedPreferences
import androidx.core.content.edit

// Nebula: the looks of widgets that have no id yet, by the place each waits in
// (data/WidgetPlace). Each is taken once, by the id its widget is given.
internal class WaitingLooks(private val store: SharedPreferences) {

    fun all(): Map<String, KeptLook> =
        store.all.mapNotNull { (place, raw) -> decode(raw as? String)?.let { place to it } }.toMap()

    // Beside whatever waits already, on disk when it returns.
    fun add(looks: Map<String, KeptLook>) = store.edit(commit = true) {
        looks.forEach { (place, look) ->
            putString(place, KeptLooks.json.encodeToString(KeptLook.serializer(), look))
        }
    }

    // Only those waiting in these places stay.
    fun keepOnly(places: Set<String>) = store.edit(commit = true) {
        (store.all.keys - places).forEach { remove(it) }
    }

    fun take(place: String): KeptLook? {
        val look = decode(store.getString(place, null))
        store.edit { remove(place) }
        return look
    }

    private fun decode(raw: String?): KeptLook? =
        raw?.let { runCatching { KeptLooks.json.decodeFromString(KeptLook.serializer(), it) }.getOrNull() }
}
