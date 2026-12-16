package com.supernova.launcher.ui

// Nebula: an icon pack drawable's name as the Edit sheets show it: words
// rather than a resource name ("_text_drawer" is "Text drawer"). A name
// with nothing but separators stays as it is.
internal fun readableIconName(name: String): String {
    val words = name.split('_', '-', ' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return name
    return words.joinToString(" ").lowercase().replaceFirstChar { it.titlecase() }
}
