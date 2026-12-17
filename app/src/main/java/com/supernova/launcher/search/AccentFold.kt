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

    private fun plain(c: Char): Char =
        if (c.code < ASCII_END || c.isSurrogate()) c else ContactRanking.fold(c.toString()).singleOrNull() ?: c

    private const val ASCII_END = 0x80
}
