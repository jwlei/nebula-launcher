package com.jwlei.nebula.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.jsonObject

// Nebula: LauncherPrefs in a backup: every setting side by side under its
// field's name, as they were before they had groups. So a backup from then
// restores, one from now restores there, and a setting may change group.
@OptIn(ExperimentalSerializationApi::class)
internal object FlatPrefs : JsonTransformingSerializer<LauncherPrefs>(LauncherPrefs.generatedSerializer()) {

    // Each group's name, and those of the settings in it.
    private val groups: Map<String, Set<String>> by lazy {
        val all = LauncherPrefs.generatedSerializer().descriptor
        (0 until all.elementsCount).filter { all.isGroup(it) }
            .associate { all.getElementName(it) to all.getElementDescriptor(it).elementNames.toSet() }
    }

    override fun transformSerialize(element: JsonElement): JsonElement {
        val out = LinkedHashMap<String, JsonElement>()
        element.jsonObject.forEach { (name, value) ->
            if (name in groups) out.putAll(value.jsonObject) else out[name] = value
        }
        return JsonObject(out)
    }

    override fun transformDeserialize(element: JsonElement): JsonElement {
        val flat = element.jsonObject
        val grouped = groups.values.flatten().toSet()
        val inGroups = groups.mapValues { (_, names) -> JsonObject(flat.filterKeys { it in names }) }
        return JsonObject(flat.filterKeys { it !in grouped } + inGroups)
    }
}

// Nebula: whether LauncherPrefs' element is a group. No setting is a class
// itself: each is a flag, a number, a text, an enum's name or a set of texts.
@OptIn(ExperimentalSerializationApi::class)
internal fun SerialDescriptor.isGroup(index: Int): Boolean =
    getElementDescriptor(index).kind == StructureKind.CLASS
