package com.supernova.launcher.search

// Nebula: app search ignores accents, as contact and Settings search do:
// "musica" finds Música, and "café" finds Cafe. Letter for letter, on the
// label and the query alike: an accented letter becomes its plain one, and
// a letter that doesn't come apart that way (a Korean syllable, which
// would come apart into its parts) stays as it is. So a label keeps its
// length, and the ranges AppMatcher returns still point at the letters the
// search window shows in bold.
internal object AccentFold {

    fun fold(text: String): String =
        if (text.all { it.code < ASCII_END }) text else String(CharArray(text.length) { plain(text[it]) })

    // Whether label begins with what was typed, accents and case aside, as
    // the search matches it: "musi" begins Música. Letter for letter, so the
    // rest of the name is label.substring(query.length), in its own letters.
    fun startsWith(label: String, query: String): Boolean = fold(label).startsWith(fold(query), ignoreCase = true)

    fun contains(label: String, query: String): Boolean = fold(label).contains(fold(query), ignoreCase = true)

    // The same as startsWith with more of the name to come: what a
    // completion shows.
    fun goesOn(label: String, query: String): Boolean = label.length > query.length && startsWith(label, query)

    private fun plain(c: Char): Char =
        if (c.code < ASCII_END || c.isSurrogate()) c else ContactRanking.fold(c.toString()).singleOrNull() ?: c

    private const val ASCII_END = 0x80
}
