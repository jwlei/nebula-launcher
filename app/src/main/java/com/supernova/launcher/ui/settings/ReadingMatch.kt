package com.supernova.launcher.ui.settings

import com.supernova.launcher.search.AppMatcher
import com.supernova.launcher.search.JapaneseSearch

// Nebula: a Japanese settings row found by how it is read, typed in kana or
// romaji: "せってい" and "settei" are 設定. Texts and words as SearchMatch has
// them, folded.
internal object ReadingMatch {

    // Only as typed: a synonym is another word, not another way to write it.
    fun of(text: String, forms: List<String>): AppMatcher.Match? = JapaneseSearch.match(text, forms.first())

    // Whether text has the word in one of its forms, or is read as it.
    fun holds(text: String, forms: List<String>): Boolean = forms.any(text::contains) || of(text, forms) != null

    // For a row found only with the help of a reading: after every row found
    // without, one read in its title first, then the ones that work now.
    fun rank(title: String, found: SearchMatch.Found): Int =
        SearchMatch.END + (if (found.words.all { holds(title, it) }) 0 else PAST_TITLE) + (if (found.greyed) 1 else 0)

    private const val PAST_TITLE = 2
}
