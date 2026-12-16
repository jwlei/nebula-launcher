package com.supernova.launcher.ui.theme

import android.content.Context
import com.supernova.launcher.data.LabelOrder
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

// Nebula: the user's own themes (ThemeFile), by name, in one file in the
// app's storage. Not settings: wearing one writes the settings it holds. A
// backup carries them (BackupPayload.themes).
class SavedThemes(private val file: File) {

    constructor(context: Context) : this(File(context.filesDir, FILE))

    // An unreadable file is no themes, not a crash in Settings.
    fun all(): List<ThemeFile> {
        val kept = if (file.isFile) runCatching { json.decodeFromString(list, file.readText()) }.getOrNull() else null
        return kept.orEmpty().sortedWith(LabelOrder.by { it.name })
    }

    // Saved under its name, in place of one that had it.
    fun save(theme: ThemeFile) = write(all().filterNot { it.name == theme.name } + theme)

    fun delete(name: String) = write(all().filterNot { it.name == name })

    // False, and nothing changed, when the new name is empty or taken.
    fun rename(from: String, to: String): Boolean {
        val name = ThemeFiles.clean(to)
        val themes = all()
        val free = name.isNotEmpty() && themes.none { it.name == name }
        if (free) write(themes.map { if (it.name == from) it.copy(name = name) else it })
        return free
    }

    // A theme from outside (a file, a backup), under a name of its own: one
    // already here under its name with the same look is not added twice.
    // The theme as it is kept.
    fun add(theme: ThemeFile): ThemeFile {
        val themes = all()
        themes.firstOrNull { it.name == theme.name && ThemeFiles.sameLook(it, theme) }?.let { return it }
        val named = theme.copy(name = freeName(theme.name, themes.map { it.name }))
        write(themes + named)
        return named
    }

    private fun write(themes: List<ThemeFile>) {
        file.parentFile?.mkdirs()
        val next = File(file.parentFile, file.name + TEMP)
        next.writeText(json.encodeToString(list, themes))
        check(next.renameTo(file) || (file.delete() && next.renameTo(file))) { "couldn't save the themes" }
    }

    companion object {
        private const val FILE = "themes.json"
        private const val TEMP = ".tmp"

        private val json = Json { ignoreUnknownKeys = true }
        private val list = ListSerializer(ThemeFile.serializer())

        // "Dusk", then "Dusk 2", "Dusk 3": the first no theme has.
        fun freeName(wanted: String, taken: List<String>): String {
            val base = ThemeFiles.clean(wanted).ifEmpty { NAMELESS }
            return generateSequence(1) { it + 1 }
                .map { if (it == 1) base else base.take(ThemeFiles.NAME_MAX - SUFFIX_ROOM).trim() + " " + it }
                .first { it.isNotEmpty() && it !in taken }
        }

        // " 99": room for a number after a name at its longest.
        private const val SUFFIX_ROOM = 3

        // A file that names no theme; the sheet's own prompts always give one.
        private const val NAMELESS = "Theme"
    }
}
