package com.supernova.launcher.ui.theme

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement

// Nebula: a list of themes read one theme at a time. A theme this build
// can't read (saved by a newer one, with a surface it doesn't know) is
// left out, not the reason the whole list, or the backup holding it, can't
// be read. BackupPayload.themes reads through it, SavedThemes through each.
object ReadableThemes : KSerializer<List<ThemeFile>> {

    private val list = ListSerializer(ThemeFile.serializer())

    override val descriptor = list.descriptor

    override fun serialize(encoder: Encoder, value: List<ThemeFile>) = list.serialize(encoder, value)

    override fun deserialize(decoder: Decoder): List<ThemeFile> {
        val json = decoder as? JsonDecoder ?: return list.deserialize(decoder)
        return (json.decodeJsonElement() as? JsonArray).orEmpty().mapNotNull { each(json.json, it) }
    }

    // One theme, or null for one this build can't read: an unknown value,
    // or a format newer than the one it writes.
    fun each(json: Json, element: JsonElement): ThemeFile? =
        runCatching { json.decodeFromJsonElement(ThemeFile.serializer(), element) }.getOrNull()
            ?.takeIf { it.nebulaTheme in 1..ThemeFiles.FORMAT }
}
