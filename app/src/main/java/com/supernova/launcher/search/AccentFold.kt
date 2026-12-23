package com.supernova.launcher.search

// Nebula: app search ignores accents, as contact and Settings search do:
// "musica" finds Música, and "café" finds Cafe. Folded letter for letter, one
// that comes apart into several (a Korean syllable) left as it is: a label
// keeps its length, so the ranges AppMatcher returns still point at the
// letters the search window shows in bold.
internal object AccentFold {

    fun fold(text: String): String =
        if (text.all { it.code < ASCII_END }) text else String(CharArray(text.length) { plain(text[it]) })

    // Accents and case aside: "musi" begins Música. The rest of the name is
    // then label.substring(query.length), in its own letters.
    fun startsWith(label: String, query: String): Boolean = fold(label).startsWith(fold(query), ignoreCase = true)

    fun contains(label: String, query: String): Boolean = fold(label).contains(fold(query), ignoreCase = true)

    // startsWith, with more of the name to come: what a completion shows.
    fun goesOn(label: String, query: String): Boolean = label.length > query.length && startsWith(label, query)

    private fun plain(c: Char): Char =
        if (c.code < ASCII_END || c.isSurrogate()) c else ContactRanking.fold(c.toString()).singleOrNull() ?: c

    private const val ASCII_END = 0x80
}
