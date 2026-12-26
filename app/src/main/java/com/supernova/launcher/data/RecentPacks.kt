package com.supernova.launcher.data

// Nebula: the icon packs last picked from, newest first, for the line on top of
// Change icon. Kept with the usage counts (UsageKeys.recentIconPacks): history,
// not a setting.
object RecentPacks {

    private const val KEPT = 6
    private const val SHOWN = 5

    fun decode(stored: String?): List<String> = stored.orEmpty().split('\n').filter(String::isNotBlank)

    fun noted(stored: String?, pack: String): String =
        (listOf(pack) + decode(stored)).distinct().take(KEPT).joinToString("\n")

    // The line: the pack used last, the one applied to every icon, then the
    // others; only those still installed.
    fun line(recent: List<String>, applied: String, installed: Collection<String>): List<String> =
        (recent.take(1) + applied + recent.drop(1)).distinct().filter { it in installed }.take(SHOWN)
}
