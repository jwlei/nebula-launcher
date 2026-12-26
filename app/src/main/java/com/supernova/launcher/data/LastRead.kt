package com.supernova.launcher.data

// Nebula: the last two texts read and what they held: the drawer goes between
// its settings as stored and as another tab has them (DrawerTabOrder). A setting kept as JSON is
// asked for per draw and per bind, too often to parse it each time.
internal class LastRead<T>(private val blank: T, private val read: (String) -> T) {
    @Volatile
    private var last: List<Pair<String, T>> = emptyList()

    fun of(stored: String): T {
        if (stored.isBlank()) return blank
        val kept = last
        val found = kept.firstOrNull { (key, _) -> key == stored }
            ?: (stored to read(stored)).also { last = listOf(it) + kept.take(1) }
        return found.second
    }
}
