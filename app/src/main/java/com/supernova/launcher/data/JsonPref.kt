package com.supernova.launcher.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

// Nebula: settings kept together as one JSON pref: "" for the defaults,
// which also stand in for what can't be read (onBroken hears why).
internal class JsonPref<T>(
    private val serializer: KSerializer<T>,
    private val default: T,
    private val onBroken: (Throwable) -> Unit = {}
) {
    fun encode(value: T): String = if (value == default) "" else json.encodeToString(serializer, value)

    fun decode(stored: String): T =
        if (stored.isBlank()) {
            default
        } else {
            runCatching { json.decodeFromString(serializer, stored) }.onFailure(onBroken).getOrDefault(default)
        }

    private companion object {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }
}
