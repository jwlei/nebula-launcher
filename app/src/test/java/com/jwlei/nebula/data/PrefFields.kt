package com.jwlei.nebula.data

import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.elementNames

// Nebula: LauncherPrefs' fields, for the tests that hold each of them to
// something: its own and those of every group.
internal object PrefFields {

    private val prefs: SerialDescriptor = LauncherPrefs.generatedSerializer().descriptor

    // Each group's name and its settings.
    val groups: Map<String, List<String>> = (0 until prefs.elementsCount).filter { prefs.isGroup(it) }
        .associate { prefs.getElementName(it) to prefs.getElementDescriptor(it).elementNames.toList() }

    // The settings that stand in no group.
    val ungrouped: List<String> = prefs.elementNames - groups.keys

    val all: List<String> = ungrouped + groups.values.flatten()
}
