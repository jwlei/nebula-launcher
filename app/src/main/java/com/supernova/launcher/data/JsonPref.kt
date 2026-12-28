package com.supernova.launcher.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

// Nebula: settings kept together as one JSON pref: "" for the defaults,
// which also stand in for what can't be read (onBroken hears why). One value
// of the wrong kind costs itself alone, not all that is stored beside it.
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
            runCatching { json.decodeFromString(serializer, stored) }.onFailure(onBroken)
                .getOrElse { mended(stored) } ?: default
        }

    // Whether all of it can be read, so that writing over it loses nothing.
    fun reads(stored: String): Boolean =
        stored.isBlank() || runCatching { json.decodeFromString(serializer, stored) }.isSuccess

    // The stored text less the parts that can't be read, null with none left.
    private fun mended(stored: String): T? {
        fun read(part: JsonElement) = runCatching { json.decodeFromJsonElement(serializer, part) }
        return runCatching { json.parseToJsonElement(stored) }.getOrNull()
            ?.let { whole -> readable(whole) { read(it).isSuccess } }
            ?.let { read(it).getOrNull() }
    }

    // part as far as reads takes it, null for none of it: whole, or what is in
    // it one by one, each asked about as the only one there.
    private fun readable(part: JsonElement, reads: (JsonElement) -> Boolean): JsonElement? {
        if (reads(part)) return part
        val kept = when (part) {
            is JsonObject -> JsonObject(
                part.entries.mapNotNull { (key, value) ->
                    readable(value) { reads(JsonObject(mapOf(key to it))) }?.let { key to it }
                }.toMap()
            )
            is JsonArray -> JsonArray(part.mapNotNull { value -> readable(value) { reads(JsonArray(listOf(it))) } })
            else -> null
        }
        return kept?.takeIf(reads)
    }

    private companion object {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }
}
