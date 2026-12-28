package com.supernova.launcher.ui.theme

import android.content.Context
import com.supernova.launcher.data.LabelOrder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import java.io.File
import java.io.FileOutputStream

// Nebula: the user's own themes (ThemeFile), by name, in one file in the
// app's storage. Not settings: wearing one writes the settings it holds. A
// backup carries them (BackupPayload.themes).
//
// onChange: the file was written, on the thread that wrote it.
class SavedThemes(private val file: File, private val onChange: () -> Unit = {}) {

    constructor(context: Context, onChange: () -> Unit = {}) : this(File(context.filesDir, FILE), onChange)

    // Another one once the file has changed (WornTheme).
    fun stamp(): Any = file.lastModified() to file.length()

    // What the file holds: the themes this build reads, and the ones it
    // can't (from a newer build), kept as they are and written back with
    // every change, so going back to that build finds them again.
    private class Stored(val themes: List<ThemeFile>, val unread: List<JsonElement>)

    // An unreadable file is no themes, not a crash in Settings.
    fun all(): List<ThemeFile> = read().themes.sortedWith(LabelOrder.by { it.name })

    // Saved under its name, in place of one that had it.
    fun save(theme: ThemeFile) = edit { themes -> themes.filterNot { it.name == theme.name } + theme }

    fun delete(name: String) = edit { themes -> themes.filterNot { it.name == name } }

    // False, and nothing changed, when the new name is empty or taken.
    fun rename(from: String, to: String): Boolean {
        val name = ThemeFiles.clean(to)
        val free = name.isNotEmpty() && read().themes.none { it.name == name }
        if (free) edit { themes -> themes.map { if (it.name == from) it.copy(name = name) else it } }
        return free
    }

    // A theme from outside (a file, a backup), under a name of its own: one
    // already here under its name with the same look is not added twice.
    // The theme as it is kept.
    fun add(theme: ThemeFile): ThemeFile {
        val themes = read().themes
        themes.firstOrNull { it.name == theme.name && ThemeFiles.sameLook(it, theme) }?.let { return it }
        val named = theme.copy(name = freeName(theme.name, themes.map { it.name }))
        edit { it + named }
        return named
    }

    private fun edit(change: (List<ThemeFile>) -> List<ThemeFile>) {
        val stored = read()
        write(change(stored.themes), stored.unread)
    }

    // Each theme on its own. A file that isn't a list at all (cut short by a
    // power cut) is copied aside first, as the next change writes over it.
    private fun read(): Stored {
        val array = if (file.isFile) {
            runCatching { json.parseToJsonElement(file.readText()) as JsonArray }.getOrElse {
                keepAside()
                JsonArray(emptyList())
            }
        } else {
            JsonArray(emptyList())
        }
        val (read, unread) = array.map { it to ReadableThemes.each(json, it) }.partition { it.second != null }
        return Stored(read.mapNotNull { it.second }, unread.map { it.first })
    }

    private fun keepAside() {
        val aside = File(file.parentFile, "$UNREADABLE${file.lastModified()}.json")
        if (!aside.exists()) runCatching { file.copyTo(aside) }
    }

    // Written whole to a file beside it and synced to the disk before it
    // takes the file's place, so a crash leaves the old file or the new one.
    private fun write(themes: List<ThemeFile>, unread: List<JsonElement>) {
        file.parentFile?.mkdirs()
        val next = File(file.parentFile, file.name + TEMP)
        val all = JsonArray(themes.map { json.encodeToJsonElement(ThemeFile.serializer(), it) } + unread)
        FileOutputStream(next).use { out ->
            out.write(json.encodeToString(JsonArray.serializer(), all).toByteArray())
            out.fd.sync()
        }
        check(next.renameTo(file) || (file.delete() && next.renameTo(file))) { "couldn't save the themes" }
        onChange()
    }

    companion object {
        private const val FILE = "themes.json"
        private const val TEMP = ".tmp"
        private const val UNREADABLE = "themes.unreadable-"

        private val json = Json { ignoreUnknownKeys = true }

        // Whether add keeps the theme beside those: not one of the same name and look.
        fun isNew(theme: ThemeFile, among: List<ThemeFile>): Boolean =
            among.none { it.name == theme.name && ThemeFiles.sameLook(it, theme) }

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
