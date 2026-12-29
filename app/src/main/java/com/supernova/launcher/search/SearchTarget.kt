package com.supernova.launcher.search

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SearchBarConfig
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import java.net.URI

sealed interface SearchTarget {
    fun url(query: String): String
    fun fallbackUrl(query: String): String? = null

    companion object {
        fun configured(prefs: LauncherPrefs?): List<SearchTarget> {
            val presets = SearchChip.decode(prefs?.searchChips.orEmpty())
            // Nebula: kept with the search bars' setup.
            val custom = SearchBarConfig.decode(prefs?.searchBarConfig.orEmpty()).providers
            return presets + custom.filter { it.enabled }
        }
    }
}

@Serializable
data class CustomSearchChip(val name: String, val template: String, val enabled: Boolean = true) : SearchTarget {
    init {
        require(name.isNotBlank() && isValidTemplate(template))
    }

    // A path segment needs %20 for a space. This also works in a query string.
    override fun url(query: String): String =
        template.replace(WebEngine.QUERY_MARK, encodeQuery(query).replace("+", "%20"))

    companion object {
        private const val MAX_PORT = 65535
        private val json = Json { ignoreUnknownKeys = true }

        fun isValidTemplate(template: String): Boolean {
            // Only the path, query or fragment can vary. Never put a search in the host.
            val mark = template.indexOf(WebEngine.QUERY_MARK)
            val uri = runCatching { URI(template.replace(WebEngine.QUERY_MARK, "q")) }.getOrNull()
            return uri != null && uri.scheme == "https" && !uri.host.isNullOrEmpty() &&
                uri.userInfo == null && uri.port in -1..MAX_PORT &&
                mark >= "https://".length + uri.rawAuthority.length
        }

        // Nebula: the list as Supernova stores it, text of its own.
        fun decode(raw: String): List<CustomSearchChip> =
            ReadableChips.of(runCatching { json.parseToJsonElement(raw) }.getOrNull())
    }
}

// Nebula: the providers read one at a time: an invalid entry in a backup must
// not discard the others, nor the search bars' setup they are kept in.
object ReadableChips : KSerializer<List<CustomSearchChip>> {

    private val list = ListSerializer(CustomSearchChip.serializer())
    private val json = Json { ignoreUnknownKeys = true }

    override val descriptor = list.descriptor

    override fun serialize(encoder: Encoder, value: List<CustomSearchChip>) = list.serialize(encoder, value)

    override fun deserialize(decoder: Decoder): List<CustomSearchChip> =
        if (decoder is JsonDecoder) of(decoder.decodeJsonElement()) else list.deserialize(decoder)

    fun of(stored: JsonElement?): List<CustomSearchChip> = (stored as? JsonArray).orEmpty().mapNotNull {
        runCatching { json.decodeFromJsonElement(CustomSearchChip.serializer(), it) }.getOrNull()
    }
}
