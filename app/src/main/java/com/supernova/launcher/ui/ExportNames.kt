package com.supernova.launcher.ui

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Nebula: what the files it hands out are called.
object ExportNames {

    const val ICONS = "nebula-icons.zip"
    const val CRASH_LOG = "nebula-crash-log.txt"

    // A picture of an icon or widget that has no name of its own.
    const val PICTURE = "nebula"

    // Nebula-theme_Dusk.json: the theme's name, down to what any file
    // provider takes.
    fun theme(name: String): String {
        val safe = name.trim().replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_')
        return listOf("Nebula-theme", safe).filter { it.isNotEmpty() }.joinToString("_") + ".json"
    }

    fun backup(context: Context): String {
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
        return backup(version, Date())
    }

    // Nebula_0.3.5.37_2026-12-14_19-05-42.json: the version that wrote it
    // and a readable local time, where it ended in a raw millisecond count
    // (#296). No colons: some file providers refuse them.
    internal fun backup(version: String, at: Date): String {
        return listOf("Nebula", version, stamp(at)).filter { it.isNotEmpty() }.joinToString("_") + ".json"
    }

    // An automatic backup's copy in the user's own folder (BackupFolder),
    // named for when it was taken: Nebula-auto_2026-12-14_19-05-42.json.
    fun automatic(at: Date): String = "Nebula-auto_${stamp(at)}.json"

    private fun stamp(at: Date): String = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(at)
}
