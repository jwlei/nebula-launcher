package com.supernova.launcher.data

// Nebula: the last text read and what it held. A setting kept as JSON is
// asked for per draw and per bind, too often to parse it each time.
internal class LastRead<T>(private val blank: T, private val read: (String) -> T) {
    @Volatile
    private var last: Pair<String, T> = "" to blank

    fun of(stored: String): T {
        last.let { (key, value) -> if (key == stored) return value }
        val value = if (stored.isBlank()) blank else read(stored)
        last = stored to value
        return value
    }
}
