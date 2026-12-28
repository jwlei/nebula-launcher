package com.supernova.launcher.data

import android.content.Context
import com.supernova.launcher.Diagnostics
import java.io.IOException

// Nebula: apps' categories by package name, for the apps that say nothing of
// their own, as Nebula has no internet to ask a store: the app_categories.txt
// asset, from Lawnchair's lists (nebula/app-categories.py). Read once, off the
// main thread, as the Smart folders sheet opens or by a pass once one was
// applied: nobody who leaves Smart folders alone pays for it.
object BundledCategories {

    private const val ASSET = "app_categories.txt"
    private var read: Map<String, SmartCategory>? = null

    @Synchronized
    fun of(context: Context): Map<String, SmartCategory> = read ?: load(context).also { read = it }

    private fun load(context: Context): Map<String, SmartCategory> = try {
        context.assets.open(ASSET).bufferedReader().useLines(::parse)
    } catch (e: IOException) {
        Diagnostics.caught("read app categories", e)
        emptyMap()
    }

    // "[Tools]", then its packages, one a line; "#" starts a comment.
    internal fun parse(lines: Sequence<String>): Map<String, SmartCategory> {
        val byKey = SmartCategory.entries.associateBy { it.key }
        val found = HashMap<String, SmartCategory>()
        var category: SmartCategory? = null
        lines.forEach { line ->
            when {
                line.isEmpty() || line.startsWith("#") -> Unit
                line.startsWith("[") -> category = byKey[line.removeSurrounding("[", "]")]
                else -> category?.let { found[line] = it }
            }
        }
        return found
    }
}
